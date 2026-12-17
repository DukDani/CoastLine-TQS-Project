package pt.ua.coastline.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.client.RestClient;
import pt.ua.coastline.billing.DepositSettlement;
import pt.ua.coastline.booking.Booking;
import pt.ua.coastline.booking.BookingRepository;
import pt.ua.coastline.hub.Hub;
import pt.ua.coastline.hub.HubRepository;
import pt.ua.coastline.identity.AppUser;
import pt.ua.coastline.identity.Role;
import pt.ua.coastline.identity.TokenService;
import pt.ua.coastline.pass.Deposit;
import pt.ua.coastline.pass.DepositRepository;
import pt.ua.coastline.pass.DepositStatus;
import pt.ua.coastline.pass.Pass;
import pt.ua.coastline.pass.PassProduct;
import pt.ua.coastline.pass.PassRepository;
import pt.ua.coastline.season.Season;
import pt.ua.coastline.trip.OvertimeCharge;
import pt.ua.coastline.trip.OvertimeChargeRepository;
import pt.ua.coastline.trip.OvertimeChargeStatus;
import pt.ua.coastline.trip.Trip;
import pt.ua.coastline.trip.TripRepository;
import pt.ua.coastline.vehicle.Vehicle;
import pt.ua.coastline.vehicle.VehicleRepository;
import pt.ua.coastline.vehicle.VehicleStatus;
import pt.ua.coastline.vehicle.VehicleType;

/**
 * Steps for deposit_and_overtime.feature (CL-42). Passes are bought and vehicles unlocked through the API, with the
 * payment sandbox. A trip that "has been riding for N minutes" is unlocked now and then moved back in time in the
 * database, by 30 seconds less than N minutes so that ending it a moment later still counts N started minutes.
 * "the unlock is accepted" comes from {@link PassSteps}; the hub, ending a trip and "the trip end is accepted" from
 * {@link EndTripSteps}. Passes (and with them their deposits), trips (and their charges), bookings and vehicles made
 * here are removed after each scenario.
 */
public class DepositSteps {

    private static final double METRES_PER_DEGREE = 111_194.93;
    private static final String BDD_HOLD = "sandbox_hold_bdd";

    @Autowired
    private PassRepository passes;

    @Autowired
    private DepositRepository deposits;

    @Autowired
    private OvertimeChargeRepository overtime;

    @Autowired
    private DepositSettlement settlement;

    @Autowired
    private TripRepository trips;

    @Autowired
    private BookingRepository bookings;

    @Autowired
    private VehicleRepository vehicles;

    @Autowired
    private HubRepository hubs;

    @Autowired
    private TokenService tokens;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private Clock clock;

    @Value("${local.server.port}")
    private int port;

    private final Set<String> tourists = new HashSet<>();
    private final List<String> vehicleCodes = new ArrayList<>();

    @After
    public void removeCreatedData() {
        for (String code : vehicleCodes) {
            trips.deleteAll(trips.findByVehicleCode(code));
            bookings.deleteAll(bookings.findByVehicleCode(code));
            vehicles.findByCode(code).ifPresent(vehicles::delete);
        }
        tourists.forEach(email -> passes.deleteAll(passes.findByUserEmailOrderByPurchasedAtDesc(email)));
        vehicleCodes.clear();
        tourists.clear();
    }

    @Given("tourist {string} has bought a {word} pass with card {string}")
    public void touristHasBoughtAPassWithCard(String email, String product, String card) {
        tourists.add(email);
        int status = client().post()
                .uri("/api/passes")
                .headers(headers -> headers.setBearerAuth(touristToken(email)))
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"product\":\"" + product + "\",\"paymentMethod\":\"" + card + "\"}")
                .exchange((request, response) -> response.getStatusCode().value());
        assertThat(status).isEqualTo(201);
    }

    @Given("tourist {string} unlocked vehicle {string} with what they bought and ended the trip at hub {string}")
    public void touristUnlockedAndEndedTheTrip(String email, String code, String hubCode) {
        vehicleAt(code, 5, hubCode);
        Long tripId = unlock(email, code);
        int status = client().post()
                .uri("/api/trips/{id}/end", tripId)
                .headers(headers -> headers.setBearerAuth(touristToken(email)))
                .exchange((request, response) -> response.getStatusCode().value());
        assertThat(status).isEqualTo(200);
    }

    @Given("tourist {string} has been riding vehicle {string} with what they bought for {int} minutes, now {int} metres from hub {string}")
    public void touristHasBeenRiding(String email, String code, int minutes, int metres, String hubCode) {
        vehicleAt(code, metres, hubCode);
        Long tripId = unlock(email, code);
        jdbc.update("UPDATE trip SET started_at = ? WHERE id = ?", Timestamp.from(startedMinutesAgo(minutes)), tripId);
    }

    @Given("tourist {string} booked vehicle {string} for {int} minutes and has been riding it for {int} minutes, now {int} metres from hub {string}")
    public void touristBookedAndHasBeenRiding(String email, String code, int bookedMinutes, int minutes, int metres,
            String hubCode) {
        Vehicle vehicle = vehicleAt(code, metres, hubCode);
        vehicle.setStatus(VehicleStatus.RESERVED);
        vehicles.save(vehicle);
        Instant now = clock.instant();
        Booking booking = bookings.save(new Booking(code, email, now, now.plus(Duration.ofMinutes(bookedMinutes))));
        int status = client().post()
                .uri("/api/bookings/{id}/unlock", booking.getId())
                .headers(headers -> headers.setBearerAuth(touristToken(email)))
                .exchange((request, response) -> response.getStatusCode().value());
        assertThat(status).isEqualTo(201);
        Instant start = startedMinutesAgo(minutes);
        jdbc.update("UPDATE trip SET started_at = ?, booked_until = ? WHERE vehicle_code = ? AND ended_at IS NULL",
                Timestamp.from(start), Timestamp.from(start.plus(Duration.ofMinutes(bookedMinutes))), code);
    }

    @Given("tourist {string} has a {word} pass first unlocked {word} with its deposit held")
    public void touristHasAPassWithItsDepositHeld(String email, String product, String when) {
        tourists.add(email);
        Instant unlockedAt = switch (when) {
            case "today" -> clock.instant().minusSeconds(60);
            case "yesterday" -> LocalDate.now(clock).minusDays(1).atTime(LocalTime.NOON).atZone(clock.getZone())
                    .toInstant();
            default -> throw new IllegalArgumentException("Unknown day " + when);
        };
        Pass pass = new Pass(email, PassProduct.valueOf(product), Season.LOW, 600, "bdd-pass",
                unlockedAt.minusSeconds(3600), "pm_card_visa");
        pass.recordUnlock(unlockedAt, clock.getZone());
        pass = passes.save(pass);
        // the sandbox keeps no holds, so any reference can be captured or released
        deposits.save(new Deposit(pass.getId(), email, 2000, BDD_HOLD, unlockedAt));
    }

    @Given("tourist {string} has an unpaid overtime charge of {word} on that pass")
    public void touristHasAnUnpaidOvertimeCharge(String email, String amount) {
        Pass pass = passes.findByUserEmailOrderByPurchasedAtDesc(email).getFirst();
        String code = "OT-PAST";
        vehicleCodes.add(code);
        Trip trip = new Trip(code, email, pass.getStartedAt(), pass.getId());
        trip.finish(pass.getStartedAt().plus(Duration.ofMinutes(140)));
        trip = trips.save(trip);
        int cents = cents(amount);
        overtime.save(OvertimeCharge.unpaid(trip, cents / 20, cents, trip.getEndedAt()));
    }

    @Given("the card of tourist {string} now declines")
    public void theCardNowDeclines(String email) {
        jdbc.update("UPDATE pass SET payment_method = 'pm_card_chargeDeclined' WHERE user_email = ?", email);
    }

    @When("the deposits are settled")
    public void theDepositsAreSettled() {
        settlement.settleDue();
    }

    @Then("a deposit of {word} is {word} for tourist {string}")
    public void aDepositIs(String amount, String status, String email) {
        Deposit deposit = onlyDeposit(email);
        assertThat(deposit.getAmountCents()).isEqualTo(cents(amount));
        assertThat(deposit.getStatus()).isEqualTo(DepositStatus.valueOf(status));
    }

    @Then("tourist {string} has {int} deposit(s)")
    public void touristHasDeposits(String email, int count) {
        assertThat(deposits.findByUserEmailOrderByHeldAtDesc(email)).hasSize(count);
    }

    @Then("{word} was taken from the deposit of tourist {string}")
    public void wasTakenFromTheDeposit(String amount, String email) {
        Deposit deposit = onlyDeposit(email);
        if ("nothing".equals(amount)) {
            assertThat(deposit.getStatus()).isEqualTo(DepositStatus.RELEASED);
            assertThat(deposit.getCapturedCents()).isZero();
        } else {
            assertThat(deposit.getStatus()).isEqualTo(DepositStatus.CAPTURED);
            assertThat(deposit.getCapturedCents()).isEqualTo(cents(amount));
        }
    }

    @Then("the overtime charge of tourist {string} is {word}")
    public void theOvertimeChargeIs(String email, String status) {
        List<OvertimeCharge> mine = overtime.findByUserEmailOrderByChargedAtDesc(email);
        assertThat(mine).hasSize(1);
        assertThat(mine.getFirst().getStatus()).isEqualTo(OvertimeChargeStatus.valueOf(status));
    }

    @Then("tourist {string} was charged {word} for overtime")
    public void touristWasChargedForOvertime(String email, String amount) {
        List<OvertimeCharge> mine = overtime.findByUserEmailOrderByChargedAtDesc(email);
        assertThat(mine).allMatch(charge -> charge.getStatus() == OvertimeChargeStatus.PAID);
        assertThat(mine.stream().mapToInt(OvertimeCharge::getAmountCents).sum()).isEqualTo(cents(amount));
    }

    private Instant startedMinutesAgo(int minutes) {
        return clock.instant().minus(Duration.ofMinutes(minutes)).plusSeconds(30);
    }

    private Vehicle vehicleAt(String code, int metresNorth, String hubCode) {
        Hub hub = hubs.findByCode(hubCode).orElseThrow();
        Vehicle vehicle = new Vehicle(code, VehicleType.E_BIKE, hubCode);
        vehicle.setLatitude(hub.getLatitude() + metresNorth / METRES_PER_DEGREE);
        vehicle.setLongitude(hub.getLongitude());
        vehicleCodes.add(code);
        return vehicles.save(vehicle);
    }

    /** Unlocks through the API and returns the new trip's id. */
    private Long unlock(String email, String code) {
        tourists.add(email);
        int status = client().post()
                .uri("/api/trips")
                .headers(headers -> headers.setBearerAuth(touristToken(email)))
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"vehicleCode\":\"" + code + "\"}")
                .exchange((request, response) -> response.getStatusCode().value());
        assertThat(status).isEqualTo(201);
        return trips.findByVehicleCode(code).stream()
                .filter(trip -> trip.getEndedAt() == null)
                .map(Trip::getId)
                .findFirst()
                .orElseThrow();
    }

    private Deposit onlyDeposit(String email) {
        List<Deposit> mine = deposits.findByUserEmailOrderByHeldAtDesc(email);
        assertThat(mine).hasSize(1);
        return mine.getFirst();
    }

    private static int cents(String euros) {
        return new BigDecimal(euros).movePointRight(2).intValueExact();
    }

    private String touristToken(String email) {
        AppUser tourist = new AppUser(email, "not-used", LocalDate.of(1990, 1, 1), Role.TOURIST);
        return tokens.issue(tourist).accessToken();
    }

    private RestClient client() {
        return RestClient.create("http://localhost:" + port);
    }
}
