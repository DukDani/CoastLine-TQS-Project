package pt.ua.coastline.payment.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import pt.ua.coastline.payment.adapter.sandbox.SandboxPaymentGateway;
import pt.ua.coastline.payment.adapter.stripe.StripePaymentGateway;
import pt.ua.coastline.payment.adapter.stripe.StripeProperties;

/** The provider setting picks exactly one adapter. */
class PaymentGatewayConfigTest {

    private static final StripeProperties TEST_KEY = new StripeProperties("sk_test_synthetic", null);
    private static final StripeProperties NO_KEY = new StripeProperties(null, null);

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"sandbox", " sandbox "})
    void theSandboxIsTheDefault(String provider) {
        assertThat(PaymentGatewayConfig.forProvider(provider, NO_KEY)).isInstanceOf(SandboxPaymentGateway.class);
    }

    @Test
    void stripeIsUsedWithATestKey() {
        assertThat(PaymentGatewayConfig.forProvider("stripe", TEST_KEY)).isInstanceOf(StripePaymentGateway.class);
    }

    @Test
    void stripeWithoutATestKeyStillRefusesToStart() {
        assertThatThrownBy(() -> PaymentGatewayConfig.forProvider("stripe", NO_KEY))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sk_test_");
    }

    @Test
    void anUnknownProviderRefusesToStart() {
        assertThatThrownBy(() -> PaymentGatewayConfig.forProvider("paypal", TEST_KEY))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sandbox or stripe");
    }
}
