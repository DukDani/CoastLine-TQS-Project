package pt.ua.coastline.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import pt.ua.coastline.hub.Hub;
import pt.ua.coastline.hub.HubRepository;
import pt.ua.coastline.identity.AppUser;
import pt.ua.coastline.identity.Role;
import pt.ua.coastline.identity.TokenService;
import pt.ua.coastline.pass.PassRepository;
import pt.ua.coastline.trip.TripRepository;
import pt.ua.coastline.vehicle.Vehicle;
import pt.ua.coastline.vehicle.VehicleRepository;

/**
 * Steps for kpis.feature (CL-54). Who logs in is covered by user_roles.feature, so tokens are issued directly and
 * only their role matters here. The vehicle and trips a scenario creates are removed after it; the state history
 * rows stay, as they do in production.
 */
public class KpiSteps {

    private static final ParameterizedTypeReference<Map<String, Object>> JSON_OBJECT = new ParameterizedTypeReference<>() { };

    @Autowired
    private TokenService tokens;

    @Autowired
    private VehicleRepository vehicles;

    @Autowired
    private TripRepository trips;

    @Autowired
    private PassRepository passes;

    private RidingPass ridingPass;

    @Autowired
    private HubRepository hubs;

    @Value("${local.server.port}")
    private int port;

    private final List<String> createdVehicles = new ArrayList<>();
    private int httpStatus;
    private Map<String, Object> report;

    @After
    public void removeCreatedData() {
        if (ridingPass != null) {
            ridingPass.removeAll();
        }
        for (String code : createdVehicles) {
            trips.deleteAll(trips.findByVehicleCode(code));
            vehicles.findByCode(code).ifPresent(vehicles::delete);
        }
        createdVehicles.clear();
        report = null;
    }

    @Given("an operator has registered vehicle {string} at hub {string}")
    public void anOperatorHasRegisteredVehicle(String code, String hub) {
        // through the API, so the registration is recorded in the history like any other vehicle's
        int status = client().post()
                .uri("/api/vehicles")
                .headers(headers -> headers.setBearerAuth(tokenFor(Role.OPERATOR, "kpi.operador@example.com")))
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"code\":\"" + code + "\",\"type\":\"E_BIKE\",\"hubCode\":\"" + hub + "\"}")
                .exchange((request, response) -> response.getStatusCode().value());
        assertThat(status).isEqualTo(201);
        createdVehicles.add(code);
    }

    @Given("tourist {string} has ridden vehicle {string} and ended the trip")
    public void touristHasRiddenAndEndedTheTrip(String email, String code) {
        String token = tokenFor(Role.TOURIST, email);
        Map<String, Object> trip = client().post()
                .uri("/api/trips")
                .headers(headers -> headers.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"vehicleCode\":\"" + code + "\"}")
                .retrieve()
                .body(JSON_OBJECT);
        // a trip ends only at a hub (BR4): the vehicle is at the hub it was registered at
        Vehicle vehicle = vehicles.findByCode(code).orElseThrow();
        Hub hub = hubs.findByCode(vehicle.getHubCode()).orElseThrow();
        vehicle.setLatitude(hub.getLatitude());
        vehicle.setLongitude(hub.getLongitude());
        vehicles.save(vehicle);
        int status = client().post()
                .uri("/api/trips/{id}/end", trip.get("id"))
                .headers(headers -> headers.setBearerAuth(token))
                .exchange((request, response) -> response.getStatusCode().value());
        assertThat(status).isEqualTo(200);
    }

    @When("the municipality manager asks for the KPIs from {string} to {string} for season {string}")
    public void theManagerAsksForTheKpis(String from, String to, String season) {
        askForKpis(tokenFor(Role.MUNICIPALITY_MANAGER, "kpi.gestor@example.com"), from, to, season);
    }

    @When("the municipality manager asks for today's KPIs")
    public void theManagerAsksForTodaysKpis() {
        String today = LocalDate.now(ZoneOffset.UTC).toString();
        askForKpis(tokenFor(Role.MUNICIPALITY_MANAGER, "kpi.gestor@example.com"), today, today, null);
    }

    @When("a {string} asks for the KPIs from {string} to {string}")
    public void aRoleAsksForTheKpis(String role, String from, String to) {
        askForKpis(tokenFor(Role.valueOf(role), "kpi." + role.toLowerCase() + "@example.com"), from, to, null);
    }

    @When("someone who is not logged in asks for the KPIs from {string} to {string}")
    public void someoneNotLoggedInAsksForTheKpis(String from, String to) {
        askForKpis(null, from, to, null);
    }

    @Then("the KPI report is returned for season {string}")
    public void theKpiReportIsReturned(String season) {
        assertThat(httpStatus).isEqualTo(200);
        assertThat(report).containsEntry("season", season);
    }

    @Then("the report shows an availability target of {int} %")
    public void theReportShowsTheAvailabilityTarget(int target) {
        assertThat(report).containsEntry("availabilityTargetPercent", target);
    }

    @Then("the report shows the SLO targets of {int} ms for booking latency and {int} s for telemetry lag")
    public void theReportShowsTheSloTargets(int latencyMillis, int lagSeconds) {
        @SuppressWarnings("unchecked")
        Map<String, Object> technical = (Map<String, Object>) report.get("technicalMetrics");
        assertThat(technical)
                .containsEntry("apiP95TargetMillis", latencyMillis)
                .containsEntry("telemetryLagP95TargetSeconds", lagSeconds);
    }

    @Then("today's report has completed trips and some utilization")
    public void todaysReportHasTripsAndUtilization() {
        assertThat(((Number) report.get("tripsPerDay")).doubleValue()).isPositive();
        assertThat(((Number) report.get("utilizationPercent")).doubleValue()).isPositive();
    }

    @Then("the KPI request is forbidden")
    public void theKpiRequestIsForbidden() {
        assertThat(httpStatus).isEqualTo(403);
    }

    @Then("the KPI request needs authentication")
    public void theKpiRequestNeedsAuthentication() {
        assertThat(httpStatus).isEqualTo(401);
    }

    @Then("the KPI request is refused as invalid")
    public void theKpiRequestIsRefusedAsInvalid() {
        assertThat(httpStatus).isEqualTo(400);
    }

    /** {@code accessToken} null sends no Authorization header; {@code season} null leaves the default. */
    private void askForKpis(String accessToken, String from, String to, String season) {
        report = null;
        httpStatus = client().get()
                .uri(builder -> {
                    builder.path("/api/kpis").queryParam("from", from).queryParam("to", to);
                    if (season != null) {
                        builder.queryParam("season", season);
                    }
                    return builder.build();
                })
                .headers(headers -> {
                    if (accessToken != null) {
                        headers.setBearerAuth(accessToken);
                    }
                })
                .exchange((request, response) -> {
                    if (response.getStatusCode().value() == 200) {
                        report = response.bodyTo(JSON_OBJECT);
                    }
                    return response.getStatusCode().value();
                });
    }

    private String tokenFor(Role role, String email) {
        if (role == Role.TOURIST) {
            giveRidingPass(email);
        }
        AppUser user = new AppUser(email, "not-used", LocalDate.of(1990, 1, 1), role);
        return tokens.issue(user).accessToken();
    }

    private RestClient client() {
        return RestClient.create("http://localhost:" + port);
    }

    /** Unlocking needs a pass (US2.1); see {@link RidingPass}. */
    private void giveRidingPass(String email) {
        if (ridingPass == null) {
            ridingPass = new RidingPass(passes);
        }
        ridingPass.giveTo(email);
    }
}
