package pt.ua.coastline.simulator;

import java.time.Instant;

/** Wire format of a telemetry message. See docs/telemetry-contract.md. */
public record TelemetryMessage(
        String vehicleCode,
        Instant timestamp,
        int batteryLevel,
        String lockState,
        String hubCode,
        Double lat,
        Double lon,
        String fault) {

    public static String routingKey(String vehicleCode) {
        return "vehicle." + vehicleCode + ".telemetry";
    }
}
