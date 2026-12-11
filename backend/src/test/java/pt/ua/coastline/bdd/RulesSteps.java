package pt.ua.coastline.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import io.cucumber.java.After;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import pt.ua.coastline.identity.AppUser;
import pt.ua.coastline.identity.Role;
import pt.ua.coastline.identity.TokenService;
import pt.ua.coastline.rules.TripRulesRequest;
import pt.ua.coastline.rules.TripRulesService;
import pt.ua.coastline.zone.ZoneService;

/**
 * Steps for speed_limits_and_max_duration.feature (CL-48). Rules are read and changed through the API; after each
 * scenario they go back to the seeded ones (V17), so other features see 120 minutes and the S4 speed limits.
 * "tourist ... rode vehicle ...", "opens the dashboard" and the trip's cost come from {@link DashboardSteps}.
 */
public class RulesSteps {

    private static final ParameterizedTypeReference<Map<String, Object>> JSON_OBJECT = new ParameterizedTypeReference<>() { };

    @Autowired
    private TokenService tokens;

    @Autowired
    private TripRulesService rules;

    @Autowired
    private ZoneService zones;

    @Value("${local.server.port}")
    private int port;

    private int status;

    @After
    public void restoreTheSeededRules() {
        rules.change(new TripRulesRequest(120, 25));
        zones.changeSpeedLimit("BEACH", 15);
        zones.changeSpeedLimit("OLD-TOWN", 10);
    }

    @When("a visitor reads the town rules")
    public void aVisitorReadsTheTownRules() {
        status = client().get().uri("/api/rules").exchange((request, response) -> response.getStatusCode().value());
        assertThat(status).isEqualTo(200);
    }

    @When("the municipality manager limits zone {string} to {int} km\\/h")
    public void theManagerLimitsAZone(String zone, int kmh) {
        status = speedLimit(zone, String.valueOf(kmh));
    }

    @When("the municipality manager removes the own speed limit of zone {string}")
    public void theManagerRemovesTheOwnSpeedLimit(String zone) {
        assertThat(speedLimit(zone, "null")).isEqualTo(204);
    }

    @When("the municipality manager sets other roads to {int} km\\/h and the maximum trip duration to {int} minutes")
    public void theManagerSetsTheTripRules(int kmh, int minutes) {
        status = changeRules(Role.MUNICIPALITY_MANAGER, "manager.regras@example.com", minutes, kmh);
    }

    @When("tourist {string} tries to set the maximum trip duration to {int} minutes")
    public void aTouristTriesToSetTheMaximum(String email, int minutes) {
        status = changeRules(Role.TOURIST, email, minutes, 25);
    }

    @Then("the change of rules is accepted")
    public void theChangeIsAccepted() {
        assertThat(status).isBetween(200, 204);
    }

    @Then("the change of rules is refused as invalid")
    public void theChangeIsRefusedAsInvalid() {
        assertThat(status).isEqualTo(400);
    }

    @Then("the change of rules is forbidden")
    public void theChangeIsForbidden() {
        assertThat(status).isEqualTo(403);
    }

    @Then("zone {string} is limited to {int} km\\/h")
    public void zoneIsLimitedTo(String zone, int kmh) {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> limits = (List<Map<String, Object>>) readRules().get("zones");
        assertThat(limits).anySatisfy(limit -> {
            assertThat(limit).containsEntry("zoneCode", zone);
            assertThat(((Number) limit.get("speedLimitKmh")).intValue()).isEqualTo(kmh);
        });
    }

    @Then("other roads are limited to {int} km\\/h")
    public void otherRoadsAreLimitedTo(int kmh) {
        assertThat(((Number) readRules().get("defaultSpeedLimitKmh")).intValue()).isEqualTo(kmh);
    }

    @Then("the maximum trip duration is {int} minutes")
    public void theMaximumTripDurationIs(int minutes) {
        assertThat(((Number) readRules().get("maxTripDurationMinutes")).intValue()).isEqualTo(minutes);
    }

    private Map<String, Object> readRules() {
        return client().get().uri("/api/rules").retrieve().body(JSON_OBJECT);
    }

    private int speedLimit(String zone, String kmh) {
        return client().put()
                .uri("/api/zones/{code}/speed-limit", zone)
                .headers(headers -> headers.setBearerAuth(token(Role.MUNICIPALITY_MANAGER, "manager.regras@example.com")))
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"speedLimitKmh\":" + kmh + "}")
                .exchange((request, response) -> response.getStatusCode().value());
    }

    private int changeRules(Role role, String email, int minutes, int kmh) {
        return client().put()
                .uri("/api/rules")
                .headers(headers -> headers.setBearerAuth(token(role, email)))
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"maxTripDurationMinutes\":" + minutes + ",\"defaultSpeedLimitKmh\":" + kmh + "}")
                .exchange((request, response) -> response.getStatusCode().value());
    }

    private String token(Role role, String email) {
        return tokens.issue(new AppUser(email, "not-used", LocalDate.of(1990, 1, 1), role)).accessToken();
    }

    private RestClient client() {
        return RestClient.create("http://localhost:" + port);
    }
}
