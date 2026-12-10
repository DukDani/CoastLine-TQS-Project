package pt.ua.coastline.payment;

/**
 * Port to the payment provider (Product Specs: "isolated behind an adapter so that it can be tested and replaced").
 * Business code depends only on this interface; the adapters live in {@code payment.adapter.*}.
 */
public interface PaymentGateway {

    /** Charges the card behind the payment method once. Never throws for a declined card: that is a result. */
    PaymentResult charge(PaymentRequest request);
}
