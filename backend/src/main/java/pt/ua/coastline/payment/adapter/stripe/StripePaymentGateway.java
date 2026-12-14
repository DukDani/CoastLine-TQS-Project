package pt.ua.coastline.payment.adapter.stripe;

import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import pt.ua.coastline.payment.PaymentGateway;
import pt.ua.coastline.payment.PaymentRequest;
import pt.ua.coastline.payment.PaymentResult;
import pt.ua.coastline.payment.PaymentUnavailableException;

/**
 * Charges through Stripe test mode (CL-71): one PaymentIntent, created and confirmed in a single call with the
 * card's payment method. Only a test key is accepted, so the sandbox can never charge a real card. The tourist's email
 * is not sent to Stripe: the charge carries only the product. A hold (BR7, CL-42) is the same PaymentIntent with
 * manual capture: Stripe reserves the amount until it is captured, partly or fully, or cancelled.
 */
@Component
@ConditionalOnProperty(name = "coastline.payment.provider", havingValue = "stripe")
@EnableConfigurationProperties(StripeProperties.class)
public class StripePaymentGateway implements PaymentGateway {

    private static final ParameterizedTypeReference<Map<String, Object>> JSON_OBJECT = new ParameterizedTypeReference<>() { };
    private static final String TEST_KEY_PREFIX = "sk_test_";

    private final RestClient stripe;

    @Autowired
    public StripePaymentGateway(StripeProperties properties) {
        this(properties, RestClient.builder());
    }

    /** Lets a test bind the builder to a mock server. */
    StripePaymentGateway(StripeProperties properties, RestClient.Builder builder) {
        String key = properties.secretKey();
        if (key == null || !key.startsWith(TEST_KEY_PREFIX)) {
            throw new IllegalStateException(
                    "coastline.payment.provider=stripe needs STRIPE_SECRET_KEY set to a Stripe test key (sk_test_...)");
        }
        this.stripe = builder
                .baseUrl(properties.baseUrl())
                .defaultHeaders(headers -> headers.setBearerAuth(key))
                .build();
    }

    @Override
    public PaymentResult charge(PaymentRequest request) {
        return toResult(post("/v1/payment_intents", form(request)), "succeeded");
    }

    @Override
    public PaymentResult hold(PaymentRequest request) {
        MultiValueMap<String, String> form = form(request);
        form.add("capture_method", "manual");
        return toResult(post("/v1/payment_intents", form), "requires_capture");
    }

    @Override
    public PaymentResult capture(String holdReference, int amountCents) {
        if (amountCents <= 0) {
            throw new IllegalArgumentException("A capture takes a positive amount, got " + amountCents);
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        // Stripe frees the part of the hold that is not captured
        form.add("amount_to_capture", Integer.toString(amountCents));
        return toResult(post("/v1/payment_intents/{id}/capture", form, holdReference), "succeeded");
    }

    @Override
    public void release(String holdReference) {
        Map<String, Object> intent = post("/v1/payment_intents/{id}/cancel", new LinkedMultiValueMap<>(), holdReference);
        if (intent.get("error") != null || !"canceled".equals(intent.get("status"))) {
            throw new PaymentUnavailableException("Stripe did not release hold " + holdReference + ": "
                    + (intent.get("error") != null ? errorMessage(intent) : intent.get("status")), null);
        }
    }

    private Map<String, Object> post(String uri, MultiValueMap<String, String> form, Object... uriVariables) {
        try {
            return stripe.post()
                    .uri(uri, uriVariables)
                    // a retried request with the same key cannot charge twice
                    .header("Idempotency-Key", UUID.randomUUID().toString())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .exchange((req, response) -> {
                        Map<String, Object> body = response.bodyTo(JSON_OBJECT);
                        return answer(response.getStatusCode(), body == null ? Map.of() : body);
                    });
        } catch (RestClientException e) {
            throw new PaymentUnavailableException("Stripe could not be reached", e);
        }
    }

    private static MultiValueMap<String, String> form(PaymentRequest request) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("amount", Integer.toString(request.amountCents()));
        form.add("currency", request.currency().toLowerCase());
        form.add("payment_method", request.paymentMethod());
        form.add("description", request.description());
        form.add("confirm", "true");
        // card payments only: no redirect-based methods, so the charge is decided in this one call
        form.add("automatic_payment_methods[enabled]", "true");
        form.add("automatic_payment_methods[allow_redirects]", "never");
        return form;
    }

    /** A card error (402) becomes a declined result; any other error means Stripe could not decide. */
    private static Map<String, Object> answer(HttpStatusCode status, Map<String, Object> body) {
        if (status.is2xxSuccessful() || status.value() == 402) {
            return body;
        }
        throw new PaymentUnavailableException("Stripe answered " + status.value() + ": " + errorMessage(body), null);
    }

    /** {@code done} is the status Stripe gives when the request did what was asked. */
    private static PaymentResult toResult(Map<String, Object> body, String done) {
        if (body.get("error") != null) {
            return PaymentResult.declined(errorMessage(body));
        }
        if (done.equals(body.get("status"))) {
            return PaymentResult.approved(String.valueOf(body.get("id")));
        }
        // e.g. requires_action (3-D Secure): the web UI cannot complete it, so nothing is bought
        return PaymentResult.declined("The payment needs a step the app does not support (" + body.get("status") + ")");
    }

    @SuppressWarnings("unchecked")
    private static String errorMessage(Map<String, Object> body) {
        Object error = body.get("error");
        if (error instanceof Map<?, ?> map && map.get("message") != null) {
            return String.valueOf(((Map<String, Object>) map).get("message"));
        }
        return "no details";
    }
}
