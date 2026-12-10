package pt.ua.coastline.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import pt.ua.coastline.identity.AppUser;
import pt.ua.coastline.identity.Role;
import pt.ua.coastline.identity.TokenService;
import pt.ua.coastline.season.Season;
import pt.ua.coastline.season.SeasonCalendar;
import pt.ua.coastline.season.SeasonPeriod;
import pt.ua.coastline.season.SeasonPeriodRepository;
import pt.ua.coastline.zone.ZoneRepository;

/**
 * Steps for season_calendar.feature and zone_caps.feature (CL-47). The municipality manager acts through the API with a
 * token for that role. Periods and zones created here are removed after each scenario; the hubs, vehicles and trips
 * come from {@link EndTripSteps}, "today is in ... season" from {@link PassSteps}. The zone is removed after the hubs
 * that point at it ({@code order = 1} runs after the default after-hooks).
 */
public class SeasonRuleSteps {

    private static final String MANAGER = "helena.gestora@example.com";

    @Autowired
    private SeasonPeriodRepository periods;

    @Autowired
    private SeasonCalendar calendar;

    @Autowired
    private ZoneRepository zones;

    @Autowired
    private TokenService tokens;

    @Value("${local.server.port}")
    private int port;

    private final List<String> createdPeriods = new ArrayList<>();
    private final List<String> createdZones = new ArrayList<>();
    private int status;

    @After(order = 1)
    public void removeCreatedData() {
        periods.findAll().stream()
                .filter(period -> createdPeriods.contains(period.getName()))
                .forEach(periods::delete);
        createdZones.forEach(code -> zones.findByCode(code).ifPresent(zones::delete));
        createdPeriods.clear();
        createdZones.clear();
    }

    @Given("the season calendar has a {word} period {string} from {word} to {word}")
    public void theCalendarHasAPeriod(String season, String name, String from, String to) {
        periods.save(new SeasonPeriod(Season.valueOf(season), LocalDate.parse(from), LocalDate.parse(to), name));
        createdPeriods.add(name);
    }

    @When("the municipality manager adds a {word} period {string} from {word} to {word}")
    public void theManagerAddsAPeriod(String season, String name, String from, String to) {
        status = send("POST", "/api/seasons/periods", Map.of(
                "season", season, "startsOn", from, "endsOn", to, "name", name));
        createdPeriods.add(name);
    }

    @Then("the period is {word}")
    public void thePeriodIs(String outcome) {
        int expected = switch (outcome) {
            case "added" -> 201;
            case "refused" -> 409;
            default -> throw new IllegalArgumentException("Unknown outcome " + outcome);
        };
        assertThat(status).isEqualTo(expected);
    }

    @Then("the date {word} is in {word} season")
    public void theDateIsInSeason(String date, String season) {
        assertThat(calendar.seasonOn(LocalDate.parse(date))).isEqualTo(Season.valueOf(season));
    }

    @Given("the municipality manager adds zone {string} named {string} with caps low {int}, mid {int}, high {int} and "
            + "event {int}")
    public void theManagerAddsAZone(String code, String name, int low, int mid, int high, int event) {
        int created = send("POST", "/api/zones",
                Map.of("code", code, "name", name, "caps", caps(low, mid, high, event)));
        assertThat(created).isEqualTo(201);
        createdZones.add(code);
    }

    @Given("the municipality manager puts hubs {string} and {string} into zone {string}")
    public void theManagerPutsHubsIntoZone(String first, String second, String zoneCode) {
        for (String hub : List.of(first, second)) {
            assertThat(send("PUT", "/api/zones/" + zoneCode + "/hubs/" + hub, null)).isEqualTo(200);
        }
    }

    @When("the municipality manager changes the caps of zone {string} to low {int}, mid {int}, high {int} and "
            + "event {int}")
    public void theManagerChangesTheCaps(String code, int low, int mid, int high, int event) {
        String name = zones.findByCode(code).orElseThrow().getName();
        int changed = send("PUT", "/api/zones/" + code, Map.of("name", name, "caps", caps(low, mid, high, event)));
        assertThat(changed).isEqualTo(200);
    }

    private static Map<String, Integer> caps(int low, int mid, int high, int event) {
        return Map.of("low", low, "mid", mid, "high", high, "event", event);
    }

    /** Sends the request as the municipality manager and returns the HTTP status. */
    private int send(String method, String path, Object body) {
        RestClient.RequestBodySpec request = RestClient.create("http://localhost:" + port)
                .method(HttpMethod.valueOf(method))
                .uri(path)
                .headers(headers -> headers.setBearerAuth(managerToken()));
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).body(body);
        }
        return request.exchange((req, response) -> response.getStatusCode().value());
    }

    /** Who logs in is covered by tourist_signup_login.feature; here only the subject and role of the token matter. */
    private String managerToken() {
        return tokens.issue(new AppUser(MANAGER, "not-used", null, Role.MUNICIPALITY_MANAGER)).accessToken();
    }
}
