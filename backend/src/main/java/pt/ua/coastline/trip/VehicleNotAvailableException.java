package pt.ua.coastline.trip;

/** The vehicle is not in a state (or has not the battery, BR2) that allows the booking or unlock. */
public class VehicleNotAvailableException extends RuntimeException {

    public VehicleNotAvailableException(String code) {
        super("Vehicle " + code + " is not available");
    }
}
