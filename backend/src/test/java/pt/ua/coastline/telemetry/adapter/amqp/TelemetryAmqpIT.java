package pt.ua.coastline.telemetry.adapter.amqp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import pt.ua.coastline.TestcontainersConfiguration;
import pt.ua.coastline.vehicle.Vehicle;
import pt.ua.coastline.vehicle.VehicleRepository;

/** End-to-end through the adapter: RabbitMQ message -> listener -> domain -> Postgres. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class TelemetryAmqpIT {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private VehicleRepository repository;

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
}
