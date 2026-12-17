package pt.ua.coastline.payment.adapter.stripe;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import pt.ua.coastline.payment.PaymentRequest;
import pt.ua.coastline.payment.PaymentResult;

/**
 * Talks to Stripe's real test mode with Stripe's test card tokens. Runs only where STRIPE_SECRET_KEY holds a test
 * key, so a build without the key (forks, a fresh clone) still passes.
 */
@EnabledIfEnvironmentVariable(named = "STRIPE_SECRET_KEY", matches = "sk_test_.+")
class StripePaymentGatewayIT {

    private final StripePaymentGateway gateway =
            new StripePaymentGateway(new StripeProperties(System.getenv("STRIPE_SECRET_KEY"), null));

    @Test
    void theTestVisaCardIsCharged() {
        PaymentResult result = gateway.charge(request("pm_card_visa"));

        assertThat(result.approved()).isTrue();
        assertThat(result.reference()).startsWith("pi_");
    }

    @Test
    void theTestDeclinedCardIsDeclined() {
        PaymentResult result = gateway.charge(request("pm_card_chargeDeclined"));

        assertThat(result.approved()).isFalse();
        assertThat(result.declineReason()).isNotBlank();
    }

    @Test
    void aHoldOnTheTestVisaCardCanBePartlyCaptured() {
        PaymentResult hold = gateway.hold(request("pm_card_visa"));
        assertThat(hold.approved()).isTrue();

        PaymentResult capture = gateway.capture(hold.reference(), 300);

        assertThat(capture.approved()).isTrue();
    }

    @Test
    void aHoldOnTheTestVisaCardCanBeReleased() {
        PaymentResult hold = gateway.hold(request("pm_card_visa"));
        assertThat(hold.approved()).isTrue();

        assertThatCode(() -> gateway.release(hold.reference())).doesNotThrowAnyException();
    }

    private static PaymentRequest request(String card) {
        return new PaymentRequest("tourist@example.com", 900, "EUR", "CoastLine DAY pass (test)", card);
    }
}
