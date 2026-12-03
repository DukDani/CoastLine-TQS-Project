package pt.ua.coastline.booking;

/** BR10: two bookings for the same vehicle cannot overlap. */
public class BookingOverlapException extends RuntimeException {

    public BookingOverlapException(String vehicleCode) {
        super("Vehicle " + vehicleCode + " is already booked in part of that period");
    }
}
