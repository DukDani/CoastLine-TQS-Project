package pt.ua.coastline.trip;

/** A tourist may view and finish only their own trips. */
public class NotYourTripException extends RuntimeException {

    public NotYourTripException(Long id) {
        super("Trip " + id + " belongs to another tourist");
    }
}
