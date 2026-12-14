package pt.ua.coastline.trip;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pt.ua.coastline.pass.Pass;
import pt.ua.coastline.pass.PassProduct;
import pt.ua.coastline.pass.PassRepository;
import pt.ua.coastline.payment.PaymentGateway;
import pt.ua.coastline.payment.PaymentRequest;
import pt.ua.coastline.payment.PaymentResult;
import pt.ua.coastline.payment.PaymentUnavailableException;
import pt.ua.coastline.season.Season;

/** BR5: overtime is charged to the pass's card when the trip ends; a refused charge stays unpaid. */
@ExtendWith(MockitoExtension.class)
class OvertimeBillingTest {

    private static final String TOURIST = "rui.excesso@example.com";
    private static final Instant START = Instant.parse("2026-07-11T10:00:00Z");

    @Mock
    private OvertimeChargeRepository charges;

    @Mock
    private PassRepository passes;

    @Mock
    private PaymentGateway payments;

    private OvertimeBilling billing;

    @BeforeEach
    void setUp() {
        billing = new OvertimeBilling(new OvertimePolicy(120, 5, 20), charges, passes, payments);
    }

    private static Trip endedAfter(long minutes, Long passId, Instant bookedUntil) {
        Trip trip = new Trip("OT-003", TOURIST, START, passId, bookedUntil);
        trip.finish(START.plusSeconds(minutes * 60));
        return trip;
    }

    private void passPaidWith(String paymentMethod) {
        when(passes.findById(7L)).thenReturn(Optional.of(new Pass(TOURIST, PassProduct.DAY, Season.HIGH, 900, "x",
                START.minusSeconds(3600), paymentMethod)));
    }

    private OvertimeCharge saved() {
        ArgumentCaptor<OvertimeCharge> charge = forClass(OvertimeCharge.class);
        verify(charges).save(charge.capture());
        return charge.getValue();
    }

    @Test
    void aTripWithinTheMaximumAndGraceIsNotCharged() {
        billing.chargeFor(endedAfter(125, 7L, null));

        verifyNoInteractions(charges, payments, passes);
    }

    @Test
    void overtimeIsChargedToThePassesCard() {
        passPaidWith("pm_card_visa");
        when(payments.charge(any())).thenReturn(PaymentResult.approved("sandbox_ot"));

        billing.chargeFor(endedAfter(150, 7L, null));

        ArgumentCaptor<PaymentRequest> request = forClass(PaymentRequest.class);
        verify(payments).charge(request.capture());
        assertThat(request.getValue().amountCents()).isEqualTo(600);
        assertThat(request.getValue().paymentMethod()).isEqualTo("pm_card_visa");
        OvertimeCharge charge = saved();
        assertThat(charge.getStatus()).isEqualTo(OvertimeChargeStatus.PAID);
        assertThat(charge.getMinutes()).isEqualTo(30);
        assertThat(charge.getAmountCents()).isEqualTo(600);
        assertThat(charge.getPaymentReference()).isEqualTo("sandbox_ot");
        assertThat(charge.getPassId()).isEqualTo(7L);
    }

    @Test
    void aBookedTripIsChargedFromTheBookingsEnd() {
        passPaidWith("pm_card_visa");
        when(payments.charge(any())).thenReturn(PaymentResult.approved("sandbox_ot"));

        billing.chargeFor(endedAfter(36, 7L, START.plusSeconds(30 * 60)));

        assertThat(saved().getAmountCents()).isEqualTo(120);
    }

    @Test
    void aDeclinedChargeStaysUnpaid() {
        passPaidWith("pm_card_chargeDeclined");
        when(payments.charge(any())).thenReturn(PaymentResult.declined("Your card was declined."));

        billing.chargeFor(endedAfter(130, 7L, null));

        OvertimeCharge charge = saved();
        assertThat(charge.getStatus()).isEqualTo(OvertimeChargeStatus.UNPAID);
        assertThat(charge.getAmountCents()).isEqualTo(200);
        assertThat(charge.getPaymentReference()).isNull();
    }

    @Test
    void aChargeTheProviderCouldNotMakeStaysUnpaid() {
        passPaidWith("pm_card_visa");
        when(payments.charge(any())).thenThrow(new PaymentUnavailableException("down", null));

        billing.chargeFor(endedAfter(130, 7L, null));

        assertThat(saved().getStatus()).isEqualTo(OvertimeChargeStatus.UNPAID);
    }

    @Test
    void aPassWithoutACardLeavesTheChargeUnpaid() {
        passPaidWith(null);

        billing.chargeFor(endedAfter(130, 7L, null));

        assertThat(saved().getStatus()).isEqualTo(OvertimeChargeStatus.UNPAID);
        verifyNoInteractions(payments);
    }

    @Test
    void aTripWithoutAPassLeavesTheChargeUnpaid() {
        billing.chargeFor(endedAfter(130, null, null));

        assertThat(saved().getStatus()).isEqualTo(OvertimeChargeStatus.UNPAID);
        verifyNoInteractions(payments, passes);
    }
}
