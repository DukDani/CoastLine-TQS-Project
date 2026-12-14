package pt.ua.coastline.payment.adapter.stripe;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.emptyString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import pt.ua.coastline.payment.PaymentRequest;
import pt.ua.coastline.payment.PaymentResult;
import pt.ua.coastline.payment.PaymentUnavailableException;

class StripePaymentGatewayTest {

    private static final String TEST_KEY = "sk_test_synthetic";
    private static final String INTENTS = "https://stripe.example/v1/payment_intents";
    private static final PaymentRequest DAY_PASS =
            new PaymentRequest("tourist@example.com", 900, "EUR", "CoastLine DAY pass", "pm_card_visa");
    private static final PaymentRequest DEPOSIT =
            new PaymentRequest("tourist@example.com", 2000, "EUR", "CoastLine deposit", "pm_card_visa");

    private MockRestServiceServer stripe;
    private StripePaymentGateway gateway;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        stripe = MockRestServiceServer.bindTo(builder).build();
        gateway = new StripePaymentGateway(new StripeProperties(TEST_KEY, "https://stripe.example"), builder);
    }

    @Test
    void confirmsOnePaymentIntentWithTheCardAndNoEmail() {
        stripe.expect(requestTo(INTENTS))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer " + TEST_KEY))
                .andExpect(header("Idempotency-Key", not(emptyString())))
                .andExpect(content().formDataContains(Map.of(
                        "amount", "900",
                        "currency", "eur",
                        "payment_method", "pm_card_visa",
                        "confirm", "true",
                        "automatic_payment_methods[allow_redirects]", "never")))
                .andExpect(content().string(not(containsString("tourist"))))
                .andRespond(withSuccess("{\"id\":\"pi_123\",\"status\":\"succeeded\"}", MediaType.APPLICATION_JSON));

        PaymentResult result = gateway.charge(DAY_PASS);

        assertThat(result).isEqualTo(PaymentResult.approved("pi_123"));
        stripe.verify();
    }

    @Test
    void aCardErrorIsADeclineWithStripesMessage() {
        stripe.expect(requestTo(INTENTS)).andRespond(withStatus(HttpStatus.PAYMENT_REQUIRED)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"error\":{\"type\":\"card_error\",\"code\":\"card_declined\",\"message\":\"Your card was declined.\"}}"));

        PaymentResult result = gateway.charge(DAY_PASS);

        assertThat(result).isEqualTo(PaymentResult.declined("Your card was declined."));
    }

    @Test
    void aPaymentThatNeedsAnotherStepIsNotBought() {
        stripe.expect(requestTo(INTENTS))
                .andRespond(withSuccess("{\"id\":\"pi_456\",\"status\":\"requires_action\"}", MediaType.APPLICATION_JSON));

        PaymentResult result = gateway.charge(DAY_PASS);

        assertThat(result.approved()).isFalse();
        assertThat(result.declineReason()).contains("requires_action");
    }

    @Test
    void aServerErrorMeansThePaymentIsUnavailable() {
        stripe.expect(requestTo(INTENTS)).andRespond(withServerError());

        assertThatThrownBy(() -> gateway.charge(DAY_PASS)).isInstanceOf(PaymentUnavailableException.class);
    }

    @Test
    void aRejectedKeyMeansThePaymentIsUnavailable() {
        stripe.expect(requestTo(INTENTS)).andRespond(withStatus(HttpStatus.UNAUTHORIZED)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"error\":{\"type\":\"invalid_request_error\",\"message\":\"Invalid API Key provided\"}}"));

        assertThatThrownBy(() -> gateway.charge(DAY_PASS))
                .isInstanceOf(PaymentUnavailableException.class)
                .hasMessageContaining("401");
    }

    @Test
    void aHoldIsAPaymentIntentWithManualCapture() {
        stripe.expect(requestTo(INTENTS))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().formDataContains(Map.of(
                        "amount", "2000",
                        "payment_method", "pm_card_visa",
                        "confirm", "true",
                        "capture_method", "manual")))
                .andRespond(withSuccess("{\"id\":\"pi_hold\",\"status\":\"requires_capture\"}", MediaType.APPLICATION_JSON));

        PaymentResult result = gateway.hold(DEPOSIT);

        assertThat(result).isEqualTo(PaymentResult.approved("pi_hold"));
        stripe.verify();
    }

    @Test
    void aHoldOnADeclinedCardIsADecline() {
        stripe.expect(requestTo(INTENTS)).andRespond(withStatus(HttpStatus.PAYMENT_REQUIRED)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"error\":{\"type\":\"card_error\",\"message\":\"Your card was declined.\"}}"));

        assertThat(gateway.hold(DEPOSIT)).isEqualTo(PaymentResult.declined("Your card was declined."));
    }

    @Test
    void aHoldThatWasChargedAtOnceIsNotTreatedAsAHold() {
        stripe.expect(requestTo(INTENTS))
                .andRespond(withSuccess("{\"id\":\"pi_odd\",\"status\":\"succeeded\"}", MediaType.APPLICATION_JSON));

        assertThat(gateway.hold(DEPOSIT).approved()).isFalse();
    }

    @Test
    void aCaptureTakesOnlyTheAmountAskedFromTheHold() {
        stripe.expect(requestTo(INTENTS + "/pi_hold/capture"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Idempotency-Key", not(emptyString())))
                .andExpect(content().formDataContains(Map.of("amount_to_capture", "300")))
                .andRespond(withSuccess("{\"id\":\"pi_hold\",\"status\":\"succeeded\"}", MediaType.APPLICATION_JSON));

        PaymentResult result = gateway.capture("pi_hold", 300);

        assertThat(result).isEqualTo(PaymentResult.approved("pi_hold"));
        stripe.verify();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void aCaptureNeedsAPositiveAmount(int cents) {
        assertThatThrownBy(() -> gateway.capture("pi_hold", cents)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aReleaseCancelsTheHold() {
        stripe.expect(requestTo(INTENTS + "/pi_hold/cancel"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"id\":\"pi_hold\",\"status\":\"canceled\"}", MediaType.APPLICATION_JSON));

        gateway.release("pi_hold");

        stripe.verify();
    }

    @Test
    void aReleaseStripeRefusesMeansThePaymentIsUnavailable() {
        stripe.expect(requestTo(INTENTS + "/pi_gone/cancel")).andRespond(withStatus(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"error\":{\"type\":\"invalid_request_error\",\"message\":\"This PaymentIntent was already captured\"}}"));

        assertThatThrownBy(() -> gateway.release("pi_gone"))
                .isInstanceOf(PaymentUnavailableException.class)
                .hasMessageContaining("already captured");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"sk_live_synthetic", "pk_test_synthetic", "rk_test_synthetic"})
    void refusesToStartWithoutATestSecretKey(String key) {
        StripeProperties properties = new StripeProperties(key, null);

        assertThatThrownBy(() -> new StripePaymentGateway(properties))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sk_test_");
    }

    @Test
    void defaultsToStripesApi() {
        assertThat(new StripeProperties(TEST_KEY, " ").baseUrl()).isEqualTo("https://api.stripe.com");
    }
}
