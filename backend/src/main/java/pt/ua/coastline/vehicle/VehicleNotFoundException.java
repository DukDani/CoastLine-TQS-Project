package pt.ua.coastline.vehicle;

public class VehicleNotFoundException extends RuntimeException {

    public VehicleNotFoundException(String code) {
        super("Vehicle " + code + " does not exist");
    }
}
