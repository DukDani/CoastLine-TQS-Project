package pt.ua.coastline.telemetry.domain;

import java.time.Instant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.coastline.vehicle.Vehicle;
import pt.ua.coastline.vehicle.VehicleRepository;
import pt.ua.coastline.vehicle.VehicleStatus;

@Slf4j
@Service
public class TelemetryService implements TelemetryHandler {

    private final VehicleRepository repository;
    private final int lowBatteryThreshold;

    public TelemetryService(
            VehicleRepository repository,
            @Value("${coastline.telemetry.low-battery-threshold:15}") int lowBatteryThreshold) {
        this.repository = repository;
        this.lowBatteryThreshold = lowBatteryThreshold;
    }

    @Override
    @Transactional
    public void handle(TelemetryReading reading) {
        repository.findByCode(reading.vehicleCode()).ifPresentOrElse(
                vehicle -> apply(vehicle, reading),
                () -> log.warn("Telemetry for unknown vehicle {}", reading.vehicleCode()));
    }

    private void apply(Vehicle vehicle, TelemetryReading reading) {
        if (isOutOfOrder(vehicle, reading)) {
            log.debug("Ignoring out-of-order telemetry for {}", vehicle.getCode());
            return;
        }
        vehicle.setBatteryLevel(Math.clamp(reading.batteryLevel(), 0, 100));
        vehicle.setLocked(reading.locked());
        vehicle.setLatitude(reading.latitude());
        vehicle.setLongitude(reading.longitude());
        if (reading.hubCode() != null) {
            vehicle.setHubCode(reading.hubCode());
        }
        vehicle.setLastTelemetryAt(reading.timestamp());
        if (reading.hasFault()) {
            vehicle.setFault(reading.fault());
        }

        if (vehicle.getStatus() == VehicleStatus.AVAILABLE
                && (reading.hasFault() || vehicle.getBatteryLevel() < lowBatteryThreshold)) {
            repository.recordStatusChange(
                    vehicle.getCode(), vehicle.getStatus().name(), VehicleStatus.MAINTENANCE.name(),
                    "TRANSITION", Instant.now());
            vehicle.setStatus(VehicleStatus.MAINTENANCE);
            log.info("Vehicle {} moved to MAINTENANCE (battery={}, fault={})",
                    vehicle.getCode(), vehicle.getBatteryLevel(), reading.fault());
        }
    }

    private static boolean isOutOfOrder(Vehicle vehicle, TelemetryReading reading) {
        return vehicle.getLastTelemetryAt() != null
                && reading.timestamp() != null
                && reading.timestamp().isBefore(vehicle.getLastTelemetryAt());
    }
}
