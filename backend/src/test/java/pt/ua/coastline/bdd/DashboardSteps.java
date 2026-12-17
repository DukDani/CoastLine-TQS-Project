package pt.ua.coastline.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.RestClient;
import pt.ua.coastline.identity.AppUser;
import pt.ua.coastline.identity.Role;
import pt.ua.coastline.identity.TokenService;
import pt.ua.coastline.pass.Pass;
import pt.ua.coastline.pass.PassProduct;
import pt.ua.coastline.pass.PassRepository;
import pt.ua.coastline.season.Season;
import pt.ua.coastline.trip.OvertimePolicy;
import pt.ua.coastline.trip.Trip;
import pt.ua.coastline.trip.TripRepository;

/**
 * Steps for tourist_dashboard.feature (CL-46). The dashboard only reads, so trips and passes are stored directly with
 * the times a scenario needs (the trip table refers to vehicles by code, so no vehicle is created). Tourists read
 * through the API with a signed token. Everything stored here is removed after each scenario.
 */
public class DashboardSteps {

    private static final ParameterizedTypeReference<Map<String, Object>> JSON_OBJECT = new ParameterizedTypeReference<>() { };

    @Autowired
    private TripRepository trips;

    @Autowired
    private PassRepository passes;

    @Autowired
    private TokenService tokens;

    @Autowired
    private OvertimePolicy overtime;

    @Autowired
    private Clock clock;

    @Value("${local.server.port}")
    private int port;

    private final Set<String> tourists = new HashSet<>();
    private Map<String, Object> dashboard;
    private int tripStatus;

    @After
    public void removeCreatedData() {
        for (String email : tourists) {
            trips.deleteAll(trips.findByUserEmailOrderByStartedAtDesc(email));
            passes.deleteAll(passes.findByUserEmailOrderByPurchasedAtDesc(email));
        }
        tourists.clear();
        dashboard = null;
    }

    @Given("tourist {string} rode vehicle {string} for {int} minutes yesterday")
    public void touristRodeYesterday(String email, String vehicle, int minutes) {
        rode(email, vehicle, clock.instant().minus(Duration.ofDays(1)), minutes);
    }

    @Given("tourist {string} rode vehicle {string} for {int} minutes today")
    public void touristRodeToday(String email, String vehicle, int minutes) {
        // ended a minute ago, so the trip is over whatever the time of day
        rode(email, vehicle, clock.instant().minus(Duration.ofMinutes(minutes + 1L)), minutes);
    }

    @Given("tourist {string} has been riding vehicle {string} for {int} minutes")
    public void touristIsRiding(String email, String vehicle, int minutes) {
        tourists.add(email);
        trips.save(new Trip(vehicle, email, clock.instant().minus(Duration.ofMinutes(minutes))));
    }

    @Given("tourist {string} bought a {word} pass for {word} and first unlocked it today")
    public void touristBoughtAPassUnlockedToday(String email, String product, String price) {
        boughtPass(email, product, price, clock.instant());
    }

    @Given("tourist {string} bought a {word} pass for {word} and first unlocked it yesterday")
    public void touristBoughtAPassUnlockedYesterday(String email, String product, String price) {
        boughtPass(email, product, price, clock.instant().minus(Duration.ofDays(1)));
    }

    @When("tourist {string} opens the dashboard")
    public void touristOpensTheDashboard(String email) {
        tourists.add(email);
        dashboard = client().get()
                .uri("/api/dashboard")
                .headers(headers -> headers.setBearerAuth(touristToken(email)))
                .exchange((request, response) -> {
                    assertThat(response.getStatusCode().value()).isEqualTo(200);
                    return response.bodyTo(JSON_OBJECT);
                });
    }

    @When("tourist {string} asks for the trip on vehicle {string} of {string}")
    public void touristAsksForAnotherTouristsTrip(String email, String vehicle, String owner) {
        Long id = trips.findByUserEmailOrderByStartedAtDesc(owner).stream()
                .filter(trip -> trip.getVehicleCode().equals(vehicle))
                .map(Trip::getId)
                .findFirst()
                .orElseThrow();
        tripStatus = client().get()
                .uri("/api/trips/{id}", id)
                .headers(headers -> headers.setBearerAuth(touristToken(email)))
                .exchange((request, response) -> response.getStatusCode().value());
    }

    @Then("the active trip is on vehicle {string}")
    public void theActiveTripIsOnVehicle(String vehicle) {
        assertThat(map(dashboard.get("activeTrip"))).containsEntry("vehicleCode", vehicle);
    }

    @Then("the dashboard lists {int} past trip(s)")
    public void theDashboardListsPastTrips(int count) {
        assertThat(list(dashboard.get("pastTrips"))).hasSize(count);
    }

    @Then("the past trip on vehicle {string} lasted {int} minutes and cost {word}")
    public void thePastTripLastedAndCost(String vehicle, int minutes, String cost) {
        Map<String, Object> trip = list(dashboard.get("pastTrips")).stream()
                .filter(item -> vehicle.equals(item.get("vehicleCode")))
                .findFirst()
                .orElseThrow();
        assertThat(((Number) trip.get("durationMinutes")).intValue()).isEqualTo(minutes);
        assertThat(euros(trip.get("costCents"))).isEqualTo(cost);
    }

    @Then("the dashboard total charged is {word}")
    public void theDashboardTotalChargedIs(String total) {
        assertThat(euros(dashboard.get("totalChargedCents"))).isEqualTo(total);
    }

    @Then("the current pass is a {word} pass valid until 23:59 today")
    public void theCurrentPassIsValidUntil2359Today(String product) {
        Map<String, Object> pass = map(dashboard.get("currentPass"));
        assertThat(pass).containsEntry("product", product).containsEntry("status", "ACTIVE");
        ZoneId zone = clock.getZone();
        Instant lastSecond = LocalDate.now(clock).atTime(23, 59, 59).atZone(zone).toInstant();
        assertThat(Instant.parse(String.valueOf(pass.get("validUntil")))).isEqualTo(lastSecond);
    }

    @Then("the dashboard has no current pass")
    public void theDashboardHasNoCurrentPass() {
        assertThat(dashboard.get("currentPass")).isNull();
    }

    @Then("the dashboard lists a(n) {word} charge of {word} that is {word}")
    public void theDashboardListsACharge(String type, String amount, String status) {
        assertThat(list(dashboard.get("charges")))
                .anySatisfy(charge -> {
                    assertThat(charge).containsEntry("type", type).containsEntry("status", status);
                    assertThat(euros(charge.get("amountCents"))).isEqualTo(amount);
                });
    }

    @Then("the request for the trip is forbidden")
    public void theRequestForTheTripIsForbidden() {
        assertThat(tripStatus).isEqualTo(403);
    }

    private void rode(String email, String vehicle, Instant startedAt, int minutes) {
        tourists.add(email);
        Trip trip = new Trip(vehicle, email, startedAt);
        // as when a trip ends through the API, it keeps the maximum in force now (BR5)
        trip.finish(startedAt.plus(Duration.ofMinutes(minutes)), overtime.currentMaxMinutes());
        trips.save(trip);
    }

    private void boughtPass(String email, String product, String price, Instant firstUnlock) {
        tourists.add(email);
        int cents = Math.round(Float.parseFloat(price) * 100);
        Pass pass = new Pass(email, PassProduct.valueOf(product), Season.HIGH, cents, "bdd-dashboard",
                firstUnlock.minus(Duration.ofMinutes(5)));
        pass.recordUnlock(firstUnlock, clock.getZone());
        passes.save(pass);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object value) {
        assertThat(value).isInstanceOf(Map.class);
        return (Map<String, Object>) value;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> list(Object value) {
        assertThat(value).isInstanceOf(List.class);
        return (List<Map<String, Object>>) value;
    }

    private static String euros(Object cents) {
        long value = ((Number) cents).longValue();
        return String.format(Locale.ROOT, "%d.%02d", value / 100, value % 100);
    }

    private String touristToken(String email) {
        AppUser tourist = new AppUser(email, "not-used", LocalDate.of(1990, 1, 1), Role.TOURIST);
        return tokens.issue(tourist).accessToken();
    }

    private RestClient client() {
        return RestClient.create("http://localhost:" + port);
    }
}
