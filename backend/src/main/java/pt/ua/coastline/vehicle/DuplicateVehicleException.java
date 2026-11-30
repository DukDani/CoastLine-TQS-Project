package pt.ua.coastline.vehicle;

public class DuplicateVehicleException extends RuntimeException {

    public DuplicateVehicleException(String code) {
        super("Vehicle " + code + " already exists");
    }
}
