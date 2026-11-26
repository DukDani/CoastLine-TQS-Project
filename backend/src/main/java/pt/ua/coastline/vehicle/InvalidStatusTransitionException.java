package pt.ua.coastline.vehicle;

public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException(String code, VehicleStatus from, VehicleStatus to) {
        super("Vehicle " + code + " cannot change from " + from + " to " + to);
    }
}
