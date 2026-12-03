package pt.ua.coastline.booking;

/** Only the tourist who booked may unlock the booking. */
public class NotYourBookingException extends RuntimeException {

    public NotYourBookingException(Long id) {
        super("Booking " + id + " belongs to another tourist");
    }
}
