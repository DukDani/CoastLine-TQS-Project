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
 * method is refused with Stripe's reason, any other is approved. It keeps no state, so holds placed before a restart
 * can still be captured or released afterwards.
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
        return decide(request, "sandbox_");
    }

    @Override
    public PaymentResult hold(PaymentRequest request) {
        return decide(request, "sandbox_hold_");
    }

    @Override
    public PaymentResult capture(String holdReference, int amountCents) {
        if (amountCents <= 0) {
            throw new IllegalArgumentException("A capture takes a positive amount, got " + amountCents);
        }
        return PaymentResult.approved(holdReference);
    }

    @Override
    public void release(String holdReference) {
        // nothing is reserved in the sandbox, so there is nothing to free
    }

    private static PaymentResult decide(PaymentRequest request, String referencePrefix) {
        String reason = DECLINING_METHODS.get(request.paymentMethod());
        if (reason != null) {
            return PaymentResult.declined(reason);
        }
        return PaymentResult.approved(referencePrefix + UUID.randomUUID());
    }
}
