package pt.ua.coastline.vehicle;

import java.time.Instant;

public record VehicleDto(
        String code,
        VehicleType type,
        VehicleStatus status,
        int batteryLevel,
        boolean locked,
        String hubCode,
        Instant lastTelemetryAt,
        String fault) {

    public VehicleDto(
            String code,
            VehicleType type,
            VehicleStatus status,
            int batteryLevel,
            boolean locked,
            String hubCode,
            Instant lastTelemetryAt) {
        this(code, type, status, batteryLevel, locked, hubCode, lastTelemetryAt, null);
    }

    public static VehicleDto from(Vehicle v) {
        return new VehicleDto(
                v.getCode(),
                v.getType(),
                v.getStatus(),
                v.getBatteryLevel(),
                v.isLocked(),
                v.getHubCode(),
                v.getLastTelemetryAt(),
                v.getFault());
    }
}
