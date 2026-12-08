package pt.ua.coastline.payment;

/** The provider could not be reached or answered with an error that is not about the card; nothing was charged. */
public class PaymentUnavailableException extends RuntimeException {

    public PaymentUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
