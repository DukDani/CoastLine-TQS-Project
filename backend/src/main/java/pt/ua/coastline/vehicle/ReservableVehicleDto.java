package pt.ua.coastline.vehicle;

/** Public catalog fields needed to identify and reserve an available vehicle. */
public record ReservableVehicleDto(String code, VehicleType type, String hubCode) {

    public static ReservableVehicleDto from(Vehicle vehicle) {
        return new ReservableVehicleDto(vehicle.getCode(), vehicle.getType(), vehicle.getHubCode());
    }
}
