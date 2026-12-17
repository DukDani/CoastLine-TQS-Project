package pt.ua.coastline.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import pt.ua.coastline.pass.Deposit;
import pt.ua.coastline.pass.DepositRepository;
import pt.ua.coastline.pass.Pass;
import pt.ua.coastline.pass.PassProduct;
import pt.ua.coastline.pass.PassRepository;
import pt.ua.coastline.pass.PassStatus;
import pt.ua.coastline.season.Season;
import pt.ua.coastline.trip.OvertimeCharge;
import pt.ua.coastline.trip.OvertimeChargeRepository;
import pt.ua.coastline.trip.OvertimePolicy;
import pt.ua.coastline.trip.Trip;
import pt.ua.coastline.trip.TripRepository;

@ExtendWith(MockitoExtension.class)
class TouristDashboardServiceTest {

    private static final String TOURIST = "eva.painel@example.com";
    private static final ZoneId LISBON = ZoneId.of("Europe/Lisbon");
    private static final Instant NOW = Instant.parse("2026-07-10T15:00:00Z");

    @Mock
    private TripRepository trips;

    @Mock
    private PassRepository passes;

    @Mock
    private DepositRepository deposits;

    @Mock
    private OvertimeChargeRepository overtimeCharges;

    private final List<Deposit> myDeposits = new ArrayList<>();
    private final List<OvertimeCharge> myCharges = new ArrayList<>();

    private TouristDashboardService service;

    private final List<Trip> myTrips = new ArrayList<>();
    private final List<Pass> myPasses = new ArrayList<>();

    @BeforeEach
    void setUp() {
        service = new TouristDashboardService(trips, passes, deposits, overtimeCharges, new OvertimePolicy(120, 5, 20), Clock.fixed(NOW, LISBON), 2000);
        when(trips.findByUserEmailOrderByStartedAtDesc(TOURIST)).thenReturn(myTrips);
        when(passes.findByUserEmailOrderByPurchasedAtDesc(TOURIST)).thenReturn(myPasses);
        when(deposits.findByUserEmailOrderByHeldAtDesc(TOURIST)).thenReturn(myDeposits);
        when(overtimeCharges.findByUserEmailOrderByChargedAtDesc(TOURIST)).thenReturn(myCharges);
    }

    private Deposit deposit(Pass pass) {
        Deposit deposit = new Deposit(pass.getId(), TOURIST, 2000, "sandbox_hold_1", pass.getStartedAt());
        myDeposits.add(deposit);
        return deposit;
    }

    private Trip trip(long id, String vehicle, Instant startedAt, Duration lasted, Long passId) {
        Trip trip = new Trip(vehicle, TOURIST, startedAt, passId);
        ReflectionTestUtils.setField(trip, "id", id);
        if (lasted != null) {
            trip.finish(startedAt.plus(lasted));
        }
        myTrips.add(trip);
        return trip;
    }

    private Pass pass(long id, PassProduct product, int cents, Instant purchasedAt, Instant firstUnlock) {
        Pass pass = new Pass(TOURIST, product, Season.HIGH, cents, "pay-" + id, purchasedAt);
        ReflectionTestUtils.setField(pass, "id", id);
        if (firstUnlock != null) {
            pass.recordUnlock(firstUnlock, LISBON);
        }
        myPasses.add(pass);
        return pass;
    }

    @Test
    void anEmptyDashboardHasNothingAndChargesNothing() {
        TouristDashboardDto dashboard = service.dashboardOf(TOURIST);

        assertThat(dashboard.activeTrip()).isNull();
        assertThat(dashboard.pastTrips()).isEmpty();
        assertThat(dashboard.currentPass()).isNull();
        assertThat(dashboard.charges()).isEmpty();
        assertThat(dashboard.totalChargedCents()).isZero();
    }

    @Test
    void theActiveTripIsSeparateFromThePastOnesAndRunsUntilNow() {
        trip(2, "DB-002", NOW.minus(Duration.ofMinutes(10)), null, null);
        trip(1, "DB-001", NOW.minus(Duration.ofDays(1)), Duration.ofMinutes(30), null);

        TouristDashboardDto dashboard = service.dashboardOf(TOURIST);

        assertThat(dashboard.activeTrip().vehicleCode()).isEqualTo("DB-002");
        assertThat(dashboard.activeTrip().durationMinutes()).isEqualTo(10);
        assertThat(dashboard.activeTrip().endedAt()).isNull();
        assertThat(dashboard.pastTrips()).extracting(DashboardTripDto::vehicleCode, DashboardTripDto::durationMinutes,
                DashboardTripDto::costCents).containsExactly(tuple("DB-001", 30L, 0L));
    }

    @Test
    void anActiveTripPastTheMaximumShowsItsOvertimeSoFarButIsNotChargedYetBR5() {
        trip(1, "DB-001", NOW.minus(Duration.ofMinutes(130)), null, null);

        TouristDashboardDto dashboard = service.dashboardOf(TOURIST);

        assertThat(dashboard.activeTrip().costCents()).isEqualTo(200);
        assertThat(dashboard.charges()).isEmpty();
        assertThat(dashboard.totalChargedCents()).isZero();
    }

    @Test
    void anEndedTripPastTheGracePeriodIsChargedOvertimeBR5() {
        trip(1, "DB-001", NOW.minus(Duration.ofDays(1)), Duration.ofMinutes(150), null);

        TouristDashboardDto dashboard = service.dashboardOf(TOURIST);

        assertThat(dashboard.pastTrips().get(0).overtimeMinutes()).isEqualTo(30);
        assertThat(dashboard.charges()).extracting(ChargeDto::type, ChargeDto::amountCents, ChargeDto::status)
                .containsExactly(tuple(ChargeType.OVERTIME, 600L, ChargeStatus.CHARGED));
        assertThat(dashboard.charges().get(0).description()).contains("30 min").contains("DB-001");
        assertThat(dashboard.totalChargedCents()).isEqualTo(600);
    }

    @Test
    void aRunningPassIsCurrentAndItsDepositIsHeldButNotCountedBR7() {
        pass(1, PassProduct.DAY, 900, NOW.minus(Duration.ofHours(3)), NOW.minus(Duration.ofHours(2)));

        TouristDashboardDto dashboard = service.dashboardOf(TOURIST);

        assertThat(dashboard.currentPass().product()).isEqualTo(PassProduct.DAY);
        assertThat(dashboard.currentPass().status()).isEqualTo(PassStatus.ACTIVE);
        assertThat(dashboard.charges()).extracting(ChargeDto::type, ChargeDto::amountCents, ChargeDto::status)
                .containsExactly(
                        tuple(ChargeType.DEPOSIT_HOLD, 2000L, ChargeStatus.HELD),
                        tuple(ChargeType.PASS, 900L, ChargeStatus.CHARGED));
        assertThat(dashboard.totalChargedCents()).isEqualTo(900);
    }

    @Test
    void theDepositIsReleasedOnceThePassHasEndedBR7() {
        pass(1, PassProduct.DAY, 900, NOW.minus(Duration.ofDays(2)), NOW.minus(Duration.ofDays(1)));

        TouristDashboardDto dashboard = service.dashboardOf(TOURIST);

        assertThat(dashboard.currentPass()).isNull();
        assertThat(dashboard.passes()).extracting(pass -> pass.status()).containsExactly(PassStatus.EXPIRED);
        assertThat(dashboard.charges()).filteredOn(charge -> charge.type() == ChargeType.DEPOSIT_HOLD)
                .extracting(ChargeDto::status).containsExactly(ChargeStatus.RELEASED);
    }

    @Test
    void aPassNeverUnlockedHasNoDepositAndIsTheCurrentOne() {
        pass(1, PassProduct.THREE_DAY, 2200, NOW.minus(Duration.ofHours(1)), null);

        TouristDashboardDto dashboard = service.dashboardOf(TOURIST);

        assertThat(dashboard.currentPass().status()).isEqualTo(PassStatus.NOT_STARTED);
        assertThat(dashboard.charges()).extracting(ChargeDto::type).containsExactly(ChargeType.PASS);
    }

    @Test
    void aRunningPassIsPreferredToOneNotStartedYet() {
        pass(1, PassProduct.DAY, 900, NOW.minus(Duration.ofHours(3)), NOW.minus(Duration.ofHours(2)));
        pass(2, PassProduct.SEVEN_DAY, 4000, NOW.minus(Duration.ofHours(1)), null);

        assertThat(service.dashboardOf(TOURIST).currentPass().id()).isEqualTo(1L);
    }

    @Test
    void theOldestUnusedPassIsCurrentWhenNoneRuns() {
        pass(2, PassProduct.SEVEN_DAY, 4000, NOW.minus(Duration.ofHours(1)), null);
        pass(1, PassProduct.DAY, 900, NOW.minus(Duration.ofHours(3)), null);

        assertThat(service.dashboardOf(TOURIST).currentPass().id()).isEqualTo(1L);
    }

    @Test
    void aSingleTripHoldsItsDepositOnlyWhileItsTripIsGoingBR7() {
        Pass single = pass(1, PassProduct.SINGLE_TRIP, 250, NOW.minus(Duration.ofHours(1)), NOW.minus(Duration.ofMinutes(20)));
        trip(1, "DB-001", NOW.minus(Duration.ofMinutes(20)), null, single.getId());

        assertThat(service.dashboardOf(TOURIST).charges()).filteredOn(charge -> charge.type() == ChargeType.DEPOSIT_HOLD)
                .extracting(ChargeDto::status, ChargeDto::description)
                .containsExactly(tuple(ChargeStatus.HELD, "Deposit for single trip"));

        myTrips.get(0).finish(NOW);

        assertThat(service.dashboardOf(TOURIST).charges()).filteredOn(charge -> charge.type() == ChargeType.DEPOSIT_HOLD)
                .extracting(ChargeDto::status).containsExactly(ChargeStatus.RELEASED);
    }

    @Test
    void chargesAreNewestFirstAndTheTotalAddsPassesAndOvertime() {
        pass(1, PassProduct.DAY, 900, NOW.minus(Duration.ofHours(5)), NOW.minus(Duration.ofHours(4)));
        trip(1, "DB-001", NOW.minus(Duration.ofHours(4)), Duration.ofMinutes(130), 1L);

        TouristDashboardDto dashboard = service.dashboardOf(TOURIST);

        assertThat(dashboard.charges()).extracting(ChargeDto::type)
                .containsExactly(ChargeType.OVERTIME, ChargeType.DEPOSIT_HOLD, ChargeType.PASS);
        assertThat(dashboard.totalChargedCents()).isEqualTo(1100);
    }

    @Test
    void aStoredDepositIsShownAsHeldUntilItIsSettledBR7() {
        Pass day = pass(1, PassProduct.DAY, 900, NOW.minus(Duration.ofDays(2)), NOW.minus(Duration.ofDays(1)));
        deposit(day);

        assertThat(service.dashboardOf(TOURIST).charges()).filteredOn(charge -> charge.type() == ChargeType.DEPOSIT_HOLD)
                .extracting(ChargeDto::status, ChargeDto::amountCents).containsExactly(tuple(ChargeStatus.HELD, 2000L));
    }

    @Test
    void aDepositPartlyKeptForOvertimeSaysHowMuchAndIsNotCountedBR7() {
        Pass day = pass(1, PassProduct.DAY, 900, NOW.minus(Duration.ofDays(2)), NOW.minus(Duration.ofDays(1)));
        deposit(day).capture(300, NOW);

        TouristDashboardDto dashboard = service.dashboardOf(TOURIST);

        assertThat(dashboard.charges()).filteredOn(charge -> charge.type() == ChargeType.DEPOSIT_HOLD)
                .extracting(ChargeDto::status, ChargeDto::description)
                .containsExactly(tuple(ChargeStatus.CAPTURED, "Deposit for day pass, EUR 3.00 kept for unpaid overtime"));
        assertThat(dashboard.totalChargedCents()).isEqualTo(900);
    }

    @Test
    void storedOvertimeIsShownAsChargedAndCountedBR5() {
        Trip trip = trip(1, "DB-001", NOW.minus(Duration.ofDays(1)), Duration.ofMinutes(36), null);
        ReflectionTestUtils.setField(trip, "bookedUntil", trip.getStartedAt().plus(Duration.ofMinutes(30)));
        myCharges.add(OvertimeCharge.paid(trip, 6, 120, "sandbox_ot", trip.getEndedAt()));

        TouristDashboardDto dashboard = service.dashboardOf(TOURIST);

        assertThat(dashboard.pastTrips()).extracting(DashboardTripDto::overtimeMinutes, DashboardTripDto::costCents)
                .containsExactly(tuple(6L, 120L));
        assertThat(dashboard.charges()).extracting(ChargeDto::type, ChargeDto::amountCents, ChargeDto::status)
                .containsExactly(tuple(ChargeType.OVERTIME, 120L, ChargeStatus.CHARGED));
        assertThat(dashboard.totalChargedCents()).isEqualTo(120);
    }

    @Test
    void unpaidOvertimeIsListedButNotCountedAsChargedBR5() {
        Trip trip = trip(1, "DB-001", NOW.minus(Duration.ofDays(1)), Duration.ofMinutes(130), null);
        myCharges.add(OvertimeCharge.unpaid(trip, 10, 200, trip.getEndedAt()));

        TouristDashboardDto dashboard = service.dashboardOf(TOURIST);

        assertThat(dashboard.charges()).extracting(ChargeDto::type, ChargeDto::status)
                .containsExactly(tuple(ChargeType.OVERTIME, ChargeStatus.UNPAID));
        assertThat(dashboard.totalChargedCents()).isZero();
    }

    @Test
    void anActiveBookedTripCountsOvertimeFromTheBookingsEndBR5() {
        Trip trip = trip(1, "DB-001", NOW.minus(Duration.ofMinutes(40)), null, null);
        ReflectionTestUtils.setField(trip, "bookedUntil", trip.getStartedAt().plus(Duration.ofMinutes(30)));

        assertThat(service.dashboardOf(TOURIST).activeTrip().costCents()).isEqualTo(200);
    }

    @Test
    void aTripIsChargedUnderTheMaximumInForceWhenItEndedBR5() {
        Trip trip = trip(1, "DB-001", NOW.minus(Duration.ofDays(1)), null, null);
        trip.finish(trip.getStartedAt().plus(Duration.ofMinutes(100)), 90);

        assertThat(service.dashboardOf(TOURIST).pastTrips().get(0).costCents()).isEqualTo(200);
    }
}
