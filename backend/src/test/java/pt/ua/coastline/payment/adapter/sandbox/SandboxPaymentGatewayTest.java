package pt.ua.coastline.payment.adapter.sandbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import pt.ua.coastline.payment.PaymentRequest;
import pt.ua.coastline.payment.PaymentResult;

class SandboxPaymentGatewayTest {

    private final SandboxPaymentGateway gateway = new SandboxPaymentGateway();

    private static PaymentRequest paying(String method) {
        return new PaymentRequest("lena.passe@example.com", 900, "EUR", "CoastLine DAY", method);
    }

    @Test
    void aTestCardIsApprovedWithAReference() {
        PaymentResult result = gateway.charge(paying("pm_card_visa"));

        assertThat(result.approved()).isTrue();
        assertThat(result.reference()).startsWith("sandbox_");
    }

    @ParameterizedTest
    @ValueSource(strings = {"pm_card_chargeDeclined", "pm_card_chargeDeclinedInsufficientFunds", "pm_card_chargeDeclinedExpiredCard"})
    void stripesDecliningTestCardsAreDeclinedWithAReason(String method) {
        PaymentResult result = gateway.charge(paying(method));

        assertThat(result.approved()).isFalse();
        assertThat(result.reference()).isNull();
        assertThat(result.declineReason()).isNotBlank();
    }

    @Test
    void everyApprovedChargeHasItsOwnReference() {
        assertThat(gateway.charge(paying("pm_card_visa")).reference())
                .isNotEqualTo(gateway.charge(paying("pm_card_visa")).reference());
    }

    @Test
    void aHoldOnATestCardIsApprovedWithItsOwnReference() {
        PaymentResult result = gateway.hold(paying("pm_card_visa"));

        assertThat(result.approved()).isTrue();
        assertThat(result.reference()).startsWith("sandbox_hold_");
    }

    @Test
    void aHoldOnADecliningTestCardIsDeclined() {
        PaymentResult result = gateway.hold(paying("pm_card_chargeDeclined"));

        assertThat(result.approved()).isFalse();
        assertThat(result.declineReason()).isEqualTo("Your card was declined.");
    }

    @Test
    void aCaptureOfAHoldIsApprovedUnderTheHoldsReference() {
        assertThat(gateway.capture("sandbox_hold_1", 300)).isEqualTo(PaymentResult.approved("sandbox_hold_1"));
    }

    @Test
    void aCaptureNeedsAPositiveAmount() {
        assertThatThrownBy(() -> gateway.capture("sandbox_hold_1", 0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aReleaseNeedsNothingFromTheSandbox() {
        assertThatCode(() -> gateway.release("sandbox_hold_1")).doesNotThrowAnyException();
    }
}
