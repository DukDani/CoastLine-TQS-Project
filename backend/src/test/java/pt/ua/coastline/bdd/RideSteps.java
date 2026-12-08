package pt.ua.coastline.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import pt.ua.coastline.booking.Booking;
import pt.ua.coastline.booking.BookingExpiryService;
import pt.ua.coastline.booking.BookingRepository;
import pt.ua.coastline.booking.BookingStatus;
import pt.ua.coastline.identity.AppUser;
import pt.ua.coastline.identity.Role;
import pt.ua.coastline.identity.TokenService;
import pt.ua.coastline.pass.PassRepository;
import pt.ua.coastline.trip.TripRepository;
import pt.ua.coastline.vehicle.Vehicle;
import pt.ua.coastline.vehicle.VehicleRepository;
import pt.ua.coastline.vehicle.VehicleStatus;
import pt.ua.coastline.vehicle.VehicleType;

/**
 * Steps for unlock_or_book_vehicle.feature (CL-44). Tourists act through the API with a signed token; a booking that
 * "started N minutes ago" is stored directly because the API refuses bookings in the past. "Now" is fixed at the
 * start of each scenario (to the minute) so back-to-back slots line up exactly. Vehicles, bookings and trips created
 * here are removed after each scenario. "vehicle ... should be in state ..." comes from {@link LifecycleSteps}.
 */
public class RideSteps {

    @Autowired
    private VehicleRepository vehicles;

    @Autowired
    private BookingRepository bookings;

    @Autowired
    private TripRepository trips;

    @Autowired
    private PassRepository passes;

    private RidingPass ridingPass;

    @Autowired
    private BookingExpiryService expiry;

    @Autowired
    private TokenService tokens;

    @Value("${local.server.port}")
    private int port;

    private final List<String> createdVehicles = new ArrayList<>();
    private final List<Integer> raceStatuses = new ArrayList<>();
    private Instant now;
    private int httpStatus;

    @Before
    public void fixNow() {
        now = Instant.now().truncatedTo(ChronoUnit.MINUTES);
    }

    @After
    public void removeCreatedData() {
        if (ridingPass != null) {
            ridingPass.removeAll();
        }
        for (String code : createdVehicles) {
            trips.deleteAll(trips.findByVehicleCode(code));
            bookings.deleteAll(bookings.findByVehicleCode(code));
            vehicles.findByCode(code).ifPresent(vehicles::delete);
        }
        createdVehicles.clear();
        raceStatuses.clear();
    }

    @Given("vehicle {string} is {word} with battery {int} %")
    public void vehicleIsInStateWithBattery(String code, String state, int battery) {
        Vehicle vehicle = new Vehicle(code, VehicleType.E_BIKE, "HUB-TESTE");
        vehicle.setStatus(VehicleStatus.valueOf(state));
        vehicle.setBatteryLevel(battery);
        vehicles.save(vehicle);
        createdVehicles.add(code);
    }

    @Given("tourist {string} has unlocked vehicle {string}")
    public void touristHasUnlockedVehicle(String email, String code) {
        assertThat(unlock(email, code)).isEqualTo(201);
    }

    @Given("tourist {string} has booked vehicle {string} from {int} to {int} minutes from now")
    public void touristHasBookedVehicle(String email, String code, int from, int to) {
        assertThat(book(email, code, from, to)).isEqualTo(201);
    }

    @Given("tourist {string} has a booking for vehicle {string} that started {int} minutes ago")
    public void touristHasABookingThatStartedMinutesAgo(String email, String code, int minutes) {
        Instant start = now.minus(minutes, ChronoUnit.MINUTES);
        bookings.save(new Booking(code, email, start, start.plus(60, ChronoUnit.MINUTES)));
    }

    @When("tourist {string} unlocks vehicle {string}")
    public void touristUnlocksVehicle(String email, String code) {
        httpStatus = unlock(email, code);
    }

    @When("tourist {string} books vehicle {string} from {int} to {int} minutes from now")
    public void touristBooksVehicle(String email, String code, int from, int to) {
        httpStatus = book(email, code, from, to);
    }

    @When("tourists {string} and {string} both book vehicle {string} from {int} to {int} minutes from now at the same time")
    public void touristsBookAtTheSameTime(String first, String second, String code, int from, int to) throws Exception {
        CyclicBarrier startTogether = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<Integer>> results = new ArrayList<>();
            for (String email : List.of(first, second)) {
                results.add(pool.submit(() -> {
                    startTogether.await();
                    return book(email, code, from, to);
                }));
            }
            for (Future<Integer> result : results) {
                raceStatuses.add(result.get());
            }
        } finally {
            pool.shutdown();
        }
    }

    @When("tourist {string} unlocks the booking for vehicle {string}")
    public void touristUnlocksTheBooking(String email, String code) {
        Long bookingId = bookings.findByVehicleCode(code).stream()
                .filter(booking -> booking.getStatus() == BookingStatus.BOOKED)
                .findFirst().orElseThrow().getId();
        httpStatus = post("/api/bookings/" + bookingId + "/unlock", email, null);
    }

    @When("the expiry job runs")
    public void theExpiryJobRuns() {
        expiry.expireOverdue();
    }

    @Then("the response is {word}")
    public void theResponseIs(String outcome) {
        int expected = switch (outcome) {
            case "accepted" -> 201;
            case "invalid" -> 400;
            case "forbidden" -> 403;
            case "unknown" -> 404;
            case "refused" -> 409;
            default -> throw new IllegalArgumentException("Unknown outcome " + outcome);
        };
        assertThat(httpStatus).isEqualTo(expected);
    }

    @Then("exactly one of the two responses is accepted")
    public void exactlyOneOfTheTwoResponsesIsAccepted() {
        assertThat(raceStatuses).containsExactlyInAnyOrder(201, 409);
    }

    @Then("tourist {string} has an active trip")
    public void touristHasAnActiveTrip(String email) {
        assertThat(trips.existsByUserEmailAndEndedAtIsNull(email)).isTrue();
    }

    @Then("vehicle {string} has {int} booking(s)")
    public void vehicleHasBookings(String code, int count) {
        assertThat(bookings.findByVehicleCode(code)).hasSize(count);
    }

    @Then("the booking for vehicle {string} is {word}")
    public void theBookingForVehicleIs(String code, String status) {
        assertThat(bookings.findByVehicleCode(code)).singleElement()
                .satisfies(booking -> assertThat(booking.getStatus().name()).isEqualTo(status));
    }

    private int unlock(String email, String code) {
        return post("/api/trips", email, "{\"vehicleCode\":\"" + code + "\"}");
    }

    private int book(String email, String code, int fromMinutes, int toMinutes) {
        String json = "{\"vehicleCode\":\"" + code + "\",\"startsAt\":\"" + now.plus(fromMinutes, ChronoUnit.MINUTES)
                + "\",\"endsAt\":\"" + now.plus(toMinutes, ChronoUnit.MINUTES) + "\"}";
        return post("/api/bookings", email, json);
    }

    private int post(String path, String email, String json) {
        RestClient.RequestBodySpec request = RestClient.create("http://localhost:" + port)
                .post()
                .uri(path)
                .headers(headers -> headers.setBearerAuth(touristToken(email)))
                .contentType(MediaType.APPLICATION_JSON);
        if (json != null) {
            request.body(json);
        }
        return request.exchange((req, response) -> response.getStatusCode().value());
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
