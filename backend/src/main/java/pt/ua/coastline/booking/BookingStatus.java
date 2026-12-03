package pt.ua.coastline.booking;

public enum BookingStatus {
    /** Waiting for its start time and for the tourist to unlock the vehicle. */
    BOOKED,
    /** The tourist unlocked the vehicle: the booking became a trip. */
    UNLOCKED,
    /** BR11: not unlocked within 15 minutes of its start time. */
    EXPIRED
}
