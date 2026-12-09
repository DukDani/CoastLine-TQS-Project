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
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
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
import pt.ua.coastline.trip.Trip;
import pt.ua.coastline.trip.TripRepository;
import pt.ua.coastline.vehicle.Vehicle;
import pt.ua.coastline.vehicle.VehicleRepository;
import pt.ua.coastline.vehicle.VehicleType;

/**
 * Steps for end_trip_at_hub.feature (CL-45), also used by season_calendar_and_zone_caps.feature (CL-47). Test hubs are placed far from the town's real ones, and a vehicle's
 * position is set in metres north of a hub (1 degree of latitude = 111,194.93 m on the sphere the application uses).
 * Tourists start their trips through the API. Hubs, vehicles and trips created here are removed after each scenario.
 * "vehicle ... should be in state ..." comes from {@link LifecycleSteps}, "tourist ... has an active trip" from
 * {@link RideSteps}.
 */
public class EndTripSteps {

    private static final ParameterizedTypeReference<Map<String, Object>> JSON_OBJECT = new ParameterizedTypeReference<>() { };
    private static final double METRES_PER_DEGREE = 111_194.93;

    /** HTTP status and JSON body (empty when there is none) of one request. */
    private record Answer(int status, Map<String, Object> body) { }

    @Autowired
    private HubRepository hubs;

    @Autowired
    private VehicleRepository vehicles;

    @Autowired
    private TripRepository trips;

    @Autowired
    private PassRepository passes;

    private RidingPass ridingPass;

    @Autowired
    private TokenService tokens;

    @Value("${local.server.port}")
    private int port;

    private final List<String> createdHubs = new ArrayList<>();
    private final List<String> createdVehicles = new ArrayList<>();
    private final List<Integer> raceStatuses = new ArrayList<>();
    private Answer answer;

    @After
    public void removeCreatedData() {
        if (ridingPass != null) {
            ridingPass.removeAll();
        }
        for (String code : createdVehicles) {
            trips.deleteAll(trips.findByVehicleCode(code));
            vehicles.findByCode(code).ifPresent(vehicles::delete);
        }
        for (String code : createdHubs) {
            hubs.findByCode(code).ifPresent(hubs::delete);
        }
        createdVehicles.clear();
        createdHubs.clear();
        raceStatuses.clear();
        answer = null;
    }

    @Given("a hub {string} at latitude {double} and longitude {double} with capacity {int}")
    public void aHubAt(String code, double latitude, double longitude, int capacity) {
        hubs.save(new Hub(code, "Hub " + code, latitude, longitude, capacity));
        createdHubs.add(code);
    }

    @Given("a hub {string} {int} metres north of hub {string} with capacity {int}")
    public void aHubNorthOf(String code, int metres, String otherHub, int capacity) {
        Hub other = hubs.findByCode(otherHub).orElseThrow();
        aHubAt(code, other.getLatitude() + metres / METRES_PER_DEGREE, other.getLongitude(), capacity);
    }

    @Given("hub {string} already holds {int} vehicle(s)")
    public void hubAlreadyHolds(String hubCode, int count) {
        for (int i = 1; i <= count; i++) {
            String code = "H-" + hubCode + "-" + i;
            vehicles.save(new Vehicle(code, VehicleType.E_BIKE, hubCode));
            createdVehicles.add(code);
        }
    }

    @Given("tourist {string} is riding vehicle {string} which is {int} metres north of hub {string}")
    public void touristIsRidingNorthOfHub(String email, String code, int metres, String hubCode) {
        Hub hub = hubs.findByCode(hubCode).orElseThrow();
        ride(email, code, hubCode, hub.getLatitude() + metres / METRES_PER_DEGREE, hub.getLongitude());
    }

    @Given("tourist {string} is riding vehicle {string} which has no known position")
    public void touristIsRidingWithoutPosition(String email, String code) {
        ride(email, code, "HUB-E1", null, null);
    }

    @When("tourist {string} ends the trip of vehicle {string}")
    public void touristEndsTheTrip(String email, String code) {
        answer = end(email, activeTripId(email, code));
    }

    @When("tourists {string} and {string} both end their trips at the same time")
    public void touristsEndAtTheSameTime(String first, String second) throws Exception {
        CyclicBarrier startTogether = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<Answer>> results = new ArrayList<>();
            for (String email : List.of(first, second)) {
                Long tripId = activeTripId(email, null);
                results.add(pool.submit(() -> {
                    startTogether.await();
                    return end(email, tripId);
                }));
            }
            for (Future<Answer> result : results) {
                raceStatuses.add(result.get().status());
            }
        } finally {
            pool.shutdown();
        }
    }

    @Then("the trip end is {word}")
    public void theTripEndIs(String outcome) {
        int expected = switch (outcome) {
            case "accepted" -> 200;
            case "refused" -> 409;
            default -> throw new IllegalArgumentException("Unknown outcome " + outcome);
        };
        assertThat(answer.status()).isEqualTo(expected);
    }

    @Then("exactly one of the two trip ends is accepted")
    public void exactlyOneOfTheTwoTripEndsIsAccepted() {
        assertThat(raceStatuses).containsExactlyInAnyOrder(200, 409);
    }

    @Then("the refusal suggests hub {string}")
    public void theRefusalSuggestsHub(String hubCode) {
        assertThat(answer.body()).containsKey("suggestedHub");
        @SuppressWarnings("unchecked")
        Map<String, Object> suggested = (Map<String, Object>) answer.body().get("suggestedHub");
        assertThat(suggested).containsEntry("code", hubCode);
    }

    @Then("the refusal names the zone {string}")
    public void theRefusalNamesTheZone(String zoneName) {
        assertThat(answer.body()).containsEntry("fullZone", zoneName);
    }

    @Then("vehicle {string} is locked at hub {string}")
    public void vehicleIsLockedAtHub(String code, String hubCode) {
        Vehicle vehicle = vehicles.findByCode(code).orElseThrow();
        assertThat(vehicle.isLocked()).isTrue();
        assertThat(vehicle.getHubCode()).isEqualTo(hubCode);
    }

    @Then("tourist {string} has no active trip")
    public void touristHasNoActiveTrip(String email) {
        assertThat(trips.existsByUserEmailAndEndedAtIsNull(email)).isFalse();
    }

    /** Creates an available vehicle at the given position (or none) and has the tourist unlock it through the API. */
    private void ride(String email, String code, String hubCode, Double latitude, Double longitude) {
        Vehicle vehicle = new Vehicle(code, VehicleType.E_BIKE, hubCode);
        vehicle.setLatitude(latitude);
        vehicle.setLongitude(longitude);
        vehicles.save(vehicle);
        createdVehicles.add(code);
        int status = client().post()
                .uri("/api/trips")
                .headers(headers -> headers.setBearerAuth(touristToken(email)))
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"vehicleCode\":\"" + code + "\"}")
                .exchange((request, response) -> response.getStatusCode().value());
        assertThat(status).isEqualTo(201);
    }

    private Long activeTripId(String email, String vehicleCode) {
        return trips.findByUserEmailOrderByStartedAtDesc(email).stream()
                .filter(trip -> trip.getEndedAt() == null)
                .filter(trip -> vehicleCode == null || trip.getVehicleCode().equals(vehicleCode))
                .map(Trip::getId)
                .findFirst()
                .orElseThrow();
    }

    private Answer end(String email, Long tripId) {
        return client().post()
                .uri("/api/trips/{id}/end", tripId)
                .headers(headers -> headers.setBearerAuth(touristToken(email)))
                .exchange((request, response) -> {
                    Map<String, Object> body = response.bodyTo(JSON_OBJECT);
                    return new Answer(response.getStatusCode().value(), body == null ? Map.of() : body);
                });
    }

    private RestClient client() {
        return RestClient.create("http://localhost:" + port);
    }

    /** Who logs in is covered by tourist_signup_login.feature; here only the subject and role of the token matter. */
    private String touristToken(String email) {
        giveRidingPass(email);
        AppUser tourist = new AppUser(email, "not-used", LocalDate.of(1990, 1, 1), Role.TOURIST);
        return tokens.issue(tourist).accessToken();
    }

    /** Unlocking needs a pass (US2.1); see {@link RidingPass}. */
    private void giveRidingPass(String email) {
        if (ridingPass == null) {
            ridingPass = new RidingPass(passes);
        }
        ridingPass.giveTo(email);
    }
}
