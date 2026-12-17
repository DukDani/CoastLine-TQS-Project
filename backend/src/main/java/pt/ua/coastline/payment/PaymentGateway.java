package pt.ua.coastline.payment;

/**
 * Port to the payment provider (Product Specs: "isolated behind an adapter so that it can be tested and replaced").
 * Business code depends only on this interface; the adapters live in {@code payment.adapter.*}.
 */
public interface PaymentGateway {

    /** Charges the card behind the payment method once. Never throws for a declined card: that is a result. */
    PaymentResult charge(PaymentRequest request);

    /**
     * Reserves the amount on the card without taking it (BR7: the deposit). The reference of an approved hold is what
     * {@link #capture} and {@link #release} need. A declined card is a result, as for {@link #charge}.
     */
    PaymentResult hold(PaymentRequest request);

    /**
     * Takes {@code amountCents} of a hold, at most what was held; the provider frees the rest of the hold. A declined
     * capture is a result.
     */
    PaymentResult capture(String holdReference, int amountCents);

    /** Frees the whole hold, so nothing of it is ever taken. */
    void release(String holdReference);
}
