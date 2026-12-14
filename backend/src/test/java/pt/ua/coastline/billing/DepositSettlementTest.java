package pt.ua.coastline.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import pt.ua.coastline.pass.Deposit;
import pt.ua.coastline.pass.DepositRepository;
import pt.ua.coastline.pass.DepositStatus;
import pt.ua.coastline.pass.Pass;
import pt.ua.coastline.pass.PassProduct;
import pt.ua.coastline.pass.PassRepository;
import pt.ua.coastline.payment.PaymentGateway;
import pt.ua.coastline.payment.PaymentResult;
import pt.ua.coastline.payment.PaymentUnavailableException;
import pt.ua.coastline.season.Season;
import pt.ua.coastline.trip.OvertimeCharge;
import pt.ua.coastline.trip.OvertimeChargeRepository;
import pt.ua.coastline.trip.OvertimeChargeStatus;
import pt.ua.coastline.trip.Trip;
import pt.ua.coastline.trip.TripRepository;

/** BR7: when a pass ends its deposit is released, or unpaid overtime is taken from it first. */
@ExtendWith(MockitoExtension.class)
class DepositSettlementTest {

    private static final ZoneId LISBON = ZoneId.of("Europe/Lisbon");
    private static final String TOURIST = "ines.caucao@example.com";
    private static final Instant FIRST_UNLOCK = Instant.parse("2026-07-11T09:00:00Z");
    private static final Instant NEXT_DAY = Instant.parse("2026-07-12T09:00:00Z");
    private static final String HOLD = "sandbox_hold_1";

    @Mock
    private DepositRepository deposits;

    @Mock
    private PassRepository passes;

    @Mock
    private TripRepository trips;

    @Mock
    private OvertimeChargeRepository overtime;

    @Mock
    private PaymentGateway payments;

    @Mock
    private PlatformTransactionManager transactions;

    private Deposit deposit;

    private DepositSettlement settlementAt(Instant now) {
        return new DepositSettlement(deposits, passes, trips, overtime, payments, transactions,
                Clock.fixed(now, LISBON));
    }

    @BeforeEach
    void setUp() {
        lenient().when(transactions.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        deposit = new Deposit(7L, TOURIST, 2000, HOLD, FIRST_UNLOCK);
        when(deposits.findByStatus(DepositStatus.HELD)).thenReturn(List.of(deposit));
        when(deposits.findByIdForUpdate(any())).thenReturn(Optional.of(deposit));
    }

    private void aDayPassFirstUnlockedAt(Instant at) {
        Pass day = new Pass(TOURIST, PassProduct.DAY, Season.HIGH, 900, "x", at.minusSeconds(3600), "pm_card_visa");
        day.recordUnlock(at, LISBON);
        when(passes.findById(7L)).thenReturn(Optional.of(day));
    }

    private void unpaid(int... cents) {
        List<OvertimeCharge> charges = Arrays.stream(cents).mapToObj(amount -> {
            Trip trip = new Trip("OT-001", TOURIST, FIRST_UNLOCK, 7L);
            trip.finish(FIRST_UNLOCK.plusSeconds(9000));
            return OvertimeCharge.unpaid(trip, amount / 20, amount, FIRST_UNLOCK.plusSeconds(9000));
        }).toList();
        when(overtime.findByPassIdAndStatusOrderByChargedAtAscIdAsc(7L, OvertimeChargeStatus.UNPAID))
                .thenReturn(charges);
    }

    @Test
    void aPassStillRunningKeepsItsDeposit() {
        aDayPassFirstUnlockedAt(FIRST_UNLOCK);

        settlementAt(FIRST_UNLOCK.plusSeconds(3600)).settleDue();

        assertThat(deposit.getStatus()).isEqualTo(DepositStatus.HELD);
        verify(payments, never()).release(any());
        verify(payments, never()).capture(any(), anyInt());
    }

    @Test
    void anEndedPassWithNothingUnpaidHasItsDepositReleased() {
        aDayPassFirstUnlockedAt(FIRST_UNLOCK);
        unpaid();

        settlementAt(NEXT_DAY).settleDue();

        verify(payments).release(HOLD);
        assertThat(deposit.getStatus()).isEqualTo(DepositStatus.RELEASED);
        assertThat(deposit.getCapturedCents()).isZero();
    }

    @Test
    void unpaidOvertimeIsTakenFromTheDepositAndMarkedPaid() {
        aDayPassFirstUnlockedAt(FIRST_UNLOCK);
        unpaid(200, 100);
        when(payments.capture(HOLD, 300)).thenReturn(PaymentResult.approved(HOLD));

        settlementAt(NEXT_DAY).settleDue();

        assertThat(deposit.getStatus()).isEqualTo(DepositStatus.CAPTURED);
        assertThat(deposit.getCapturedCents()).isEqualTo(300);
        verify(payments, never()).release(any());
    }

    @Test
    void chargesThatDoNotFitInTheDepositStayUnpaid() {
        aDayPassFirstUnlockedAt(FIRST_UNLOCK);
        unpaid(1500, 800, 400);
        when(payments.capture(HOLD, 1900)).thenReturn(PaymentResult.approved(HOLD));

        settlementAt(NEXT_DAY).settleDue();

        List<OvertimeCharge> charges = overtime.findByPassIdAndStatusOrderByChargedAtAscIdAsc(7L,
                OvertimeChargeStatus.UNPAID);
        assertThat(charges).extracting(OvertimeCharge::getStatus)
                .containsExactly(OvertimeChargeStatus.PAID, OvertimeChargeStatus.UNPAID, OvertimeChargeStatus.PAID);
        assertThat(deposit.getCapturedCents()).isEqualTo(1900);
    }

    @Test
    void aDeclinedCaptureLeavesTheDepositHeldForTheNextRun() {
        aDayPassFirstUnlockedAt(FIRST_UNLOCK);
        unpaid(300);
        when(payments.capture(HOLD, 300)).thenReturn(PaymentResult.declined("expired"));

        settlementAt(NEXT_DAY).settleDue();

        assertThat(deposit.getStatus()).isEqualTo(DepositStatus.HELD);
    }

    @Test
    void aProviderThatIsDownLeavesTheDepositHeldForTheNextRun() {
        aDayPassFirstUnlockedAt(FIRST_UNLOCK);
        unpaid();
        doThrow(new PaymentUnavailableException("down", null)).when(payments).release(HOLD);

        settlementAt(NEXT_DAY).settleDue();

        assertThat(deposit.getStatus()).isEqualTo(DepositStatus.HELD);
    }

    @Test
    void aSingleTripsDepositIsKeptWhileItsTripRuns() {
        Pass single = new Pass(TOURIST, PassProduct.SINGLE_TRIP, Season.HIGH, 300, "x", FIRST_UNLOCK, "pm_card_visa");
        single.recordUnlock(FIRST_UNLOCK, LISBON);
        when(passes.findById(7L)).thenReturn(Optional.of(single));
        when(trips.existsByPassIdAndEndedAtIsNull(any())).thenReturn(true);

        settlementAt(NEXT_DAY).settleDue();

        assertThat(deposit.getStatus()).isEqualTo(DepositStatus.HELD);
    }

    @Test
    void aDepositWhosePassIsGoneIsReleased() {
        when(passes.findById(7L)).thenReturn(Optional.empty());
        unpaid();

        settlementAt(NEXT_DAY).settleDue();

        verify(payments).release(HOLD);
        assertThat(deposit.getStatus()).isEqualTo(DepositStatus.RELEASED);
    }
}
