package pt.ua.coastline.payment;

/**
 * One charge. {@code paymentMethod} is the provider's token for the card (for Stripe test mode, e.g.
 * {@code pm_card_visa}); the card number itself never reaches CoastLine.
 */
public record PaymentRequest(String customerEmail, int amountCents, String currency, String description,
        String paymentMethod) {
}
