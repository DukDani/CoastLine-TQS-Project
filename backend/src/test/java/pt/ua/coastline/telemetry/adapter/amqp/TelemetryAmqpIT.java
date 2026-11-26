package pt.ua.coastline.telemetry.adapter.amqp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import pt.ua.coastline.TestcontainersConfiguration;
import pt.ua.coastline.vehicle.Vehicle;
import pt.ua.coastline.vehicle.VehicleRepository;
import pt.ua.coastline.vehicle.VehicleStatus;
import pt.ua.coastline.vehicle.VehicleType;

/** End-to-end through the adapter: RabbitMQ message -> listener -> domain -> Postgres. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class TelemetryAmqpIT {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private VehicleRepository repository;

    @Autowired
    private MeterRegistry meterRegistry;

    @Test
    void publishedTelemetryUpdatesVehicle() {
        Instant now = Instant.now();
        var message = new TelemetryMessage("EB-002", now, 42, "UNLOCKED", "HUB-PRAIA", 40.63, -8.66, null);

        rabbitTemplate.convertAndSend("fleet.telemetry", "vehicle.EB-002.telemetry", message);

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            Vehicle v = repository.findByCode("EB-002").orElseThrow();
            assertThat(v.getBatteryLevel()).isEqualTo(42);
            assertThat(v.isLocked()).isFalse();
            assertThat(v.getHubCode()).isEqualTo("HUB-PRAIA");
            assertThat(v.getLastTelemetryAt()).isNotNull();
        });
    }

    @Test
    void availableVehicleWithLowBatteryMovesToMaintenanceAndLagIsMeasured() {
        Vehicle vehicle = repository.save(new Vehicle("IT-LOW", VehicleType.E_BIKE, "HUB-IT"));
        Instant publishedAt = Instant.now();
        rabbitTemplate.convertAndSend("fleet.telemetry", "vehicle.IT-LOW.telemetry",
                new TelemetryMessage("IT-LOW", publishedAt, 14, "LOCKED", "HUB-IT", 40.64, -8.65, null));

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            Vehicle updated = repository.findByCode(vehicle.getCode()).orElseThrow();
            assertThat(updated.getBatteryLevel()).isEqualTo(14);
            assertThat(updated.getStatus()).isEqualTo(VehicleStatus.MAINTENANCE);
            assertThat(meterRegistry.get("coastline.telemetry.lag").timer().count()).isPositive();
            assertThat(meterRegistry.get("coastline.telemetry.lag").timer().totalTime(TimeUnit.SECONDS))
                    .isPositive();
        });
        repository.findByCode("IT-LOW").ifPresent(repository::delete);
    }

    @Test
    void faultMovesAvailableVehicleToMaintenanceButDoesNotInterruptVehicleInUse() {
        Vehicle available = repository.save(new Vehicle("IT-FAULT", VehicleType.E_BIKE, "HUB-IT"));
        Vehicle inUse = new Vehicle("IT-INUSE", VehicleType.E_BIKE, "HUB-IT");
        inUse.setStatus(VehicleStatus.IN_USE);
        repository.save(inUse);
        Instant now = Instant.now();

        rabbitTemplate.convertAndSend("fleet.telemetry", "vehicle.IT-FAULT.telemetry",
                new TelemetryMessage("IT-FAULT", now, 90, "LOCKED", "HUB-IT", 40.64, -8.65, "BRAKE_FAILURE"));
        rabbitTemplate.convertAndSend("fleet.telemetry", "vehicle.IT-INUSE.telemetry",
                new TelemetryMessage("IT-INUSE", now, 10, "UNLOCKED", null, 40.64, -8.65, "FLAT_TYRE"));

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            assertThat(repository.findByCode(available.getCode()).orElseThrow().getStatus())
                    .isEqualTo(VehicleStatus.MAINTENANCE);
            assertThat(repository.findByCode(inUse.getCode()).orElseThrow().getStatus())
                    .isEqualTo(VehicleStatus.IN_USE);
        });
        repository.findByCode("IT-FAULT").ifPresent(repository::delete);
        repository.findByCode("IT-INUSE").ifPresent(repository::delete);
    }
}
