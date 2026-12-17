package pt.ua.coastline.payment.adapter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import pt.ua.coastline.payment.PaymentGateway;
import pt.ua.coastline.payment.adapter.sandbox.SandboxPaymentGateway;
import pt.ua.coastline.payment.adapter.stripe.StripePaymentGateway;
import pt.ua.coastline.payment.adapter.stripe.StripeProperties;

/**
 * Creates the one payment adapter that {@code coastline.payment.provider} names: {@code sandbox} (the default) or
 * {@code stripe} (Stripe test mode). Choosing it in one place means the application never has two gateways.
 */
@Configuration
@EnableConfigurationProperties(StripeProperties.class)
public class PaymentGatewayConfig {

    @Bean
    PaymentGateway paymentGateway(@Value("${coastline.payment.provider:sandbox}") String provider,
            StripeProperties stripe) {
        return forProvider(provider, stripe);
    }

    static PaymentGateway forProvider(String provider, StripeProperties stripe) {
        return switch (provider == null ? "" : provider.trim()) {
            case "sandbox", "" -> new SandboxPaymentGateway();
            case "stripe" -> new StripePaymentGateway(stripe);
            default -> throw new IllegalStateException(
                    "coastline.payment.provider must be sandbox or stripe, not " + provider);
        };
    }
}
