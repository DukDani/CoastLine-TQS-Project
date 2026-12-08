package pt.ua.coastline.payment.adapter.stripe;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Stripe test mode (CL-71). The key comes from the environment (STRIPE_SECRET_KEY) and is never committed. */
@ConfigurationProperties(prefix = "coastline.payment.stripe")
public record StripeProperties(String secretKey, String baseUrl) {

    public StripeProperties {
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = "https://api.stripe.com";
        }
    }
}
