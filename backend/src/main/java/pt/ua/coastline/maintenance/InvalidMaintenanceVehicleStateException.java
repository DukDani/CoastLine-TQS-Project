package pt.ua.coastline.maintenance;

import pt.ua.coastline.vehicle.VehicleStatus;

public class InvalidMaintenanceVehicleStateException extends RuntimeException {

    public InvalidMaintenanceVehicleStateException(String code, VehicleStatus status) {
        super("Cannot open a maintenance ticket for vehicle " + code + " while it is " + status);
    }
}
