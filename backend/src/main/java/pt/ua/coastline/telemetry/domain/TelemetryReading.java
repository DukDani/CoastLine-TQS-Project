package pt.ua.coastline.telemetry.domain;

import java.time.Instant;

/**
 * Simulator-agnostic telemetry reading. Adapters translate their wire format into this record;
 * business logic never depends on the transport (see docs/telemetry-contract.md).
 */
public record TelemetryReading(
        String vehicleCode,
        Instant timestamp,
        int batteryLevel,
        boolean locked,
        String hubCode,
        Double latitude,
        Double longitude,
        String fault) {

    public boolean hasFault() {
        return fault != null && !fault.isBlank();
    }
}
