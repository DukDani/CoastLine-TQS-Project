package pt.ua.coastline.telemetry.adapter.amqp;

import java.time.Instant;
import pt.ua.coastline.telemetry.domain.TelemetryReading;

/** Wire format published by the simulator on the {@code fleet.telemetry} exchange. */
public record TelemetryMessage(
        String vehicleCode,
        Instant timestamp,
        int batteryLevel,
        String lockState,
        String hubCode,
        Double lat,
        Double lon,
        String fault) {

    public TelemetryReading toReading() {
        return new TelemetryReading(
                vehicleCode,
                timestamp,
                batteryLevel,
                "LOCKED".equalsIgnoreCase(lockState),
                hubCode,
                lat,
                lon,
                fault);
    }
}
