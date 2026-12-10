package pt.ua.coastline.pass;

/** The card was refused, so nothing was bought (US2.1: a failed payment leaves no active pass). */
public class PaymentDeclinedException extends RuntimeException {

    public PaymentDeclinedException(String reason) {
        super("The payment was declined: " + reason);
    }
}
