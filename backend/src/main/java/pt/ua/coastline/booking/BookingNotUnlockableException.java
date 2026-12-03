package pt.ua.coastline.booking;

/** Not started yet, already used, or expired 15 minutes after its start time (BR11). */
public class BookingNotUnlockableException extends RuntimeException {

    public BookingNotUnlockableException(Long id) {
        super("Booking " + id + " cannot be unlocked now");
    }
}
