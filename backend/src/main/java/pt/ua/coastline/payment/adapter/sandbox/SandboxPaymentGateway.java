package pt.ua.coastline.payment.adapter.sandbox;

import java.util.Map;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import pt.ua.coastline.payment.PaymentGateway;
import pt.ua.coastline.payment.PaymentRequest;
import pt.ua.coastline.payment.PaymentResult;

/**
 * An in-process payment sandbox, used when no real provider is configured (local runs, tests, CI). It understands
 * the same test payment methods as Stripe test mode, so the web UI works the same with either adapter: a declining
 * method is refused with Stripe's reason, any other is approved.
 */
@Component
@ConditionalOnProperty(name = "coastline.payment.provider", havingValue = "sandbox", matchIfMissing = true)
public class SandboxPaymentGateway implements PaymentGateway {

    /** Stripe's test payment methods that decline, and the reason Stripe gives. */
    static final Map<String, String> DECLINING_METHODS = Map.of(
            "pm_card_chargeDeclined", "Your card was declined.",
            "pm_card_chargeDeclinedInsufficientFunds", "Your card has insufficient funds.",
            "pm_card_chargeDeclinedExpiredCard", "Your card has expired.");

    @Override
    public PaymentResult charge(PaymentRequest request) {
        String reason = DECLINING_METHODS.get(request.paymentMethod());
        if (reason != null) {
            return PaymentResult.declined(reason);
        }
        return PaymentResult.approved("sandbox_" + UUID.randomUUID());
    }
}
