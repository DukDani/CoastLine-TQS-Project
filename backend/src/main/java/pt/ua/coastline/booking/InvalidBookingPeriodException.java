package pt.ua.coastline.booking;

public class InvalidBookingPeriodException extends RuntimeException {

    public InvalidBookingPeriodException() {
        super("A booking must start in the future and end after it starts");
    }
}
