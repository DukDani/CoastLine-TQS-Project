package pt.ua.coastline.simulator;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.rabbitmq.RabbitMQContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Verifies the simulator honours docs/telemetry-contract.md on a real broker.
 * Messages are read as raw JSON, as any consumer would, not via Java type headers.
 */
@SpringBootTest(properties = "sim.interval-ms=3600000")
@Testcontainers
class TelemetryPublisherIT {

    @Container
    @ServiceConnection
    static RabbitMQContainer rabbit = new RabbitMQContainer("rabbitmq:4-management");

    private final JsonMapper json = JsonMapper.builder().build();

    @Autowired
    private FleetSimulator simulator;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private AmqpAdmin admin;

    @Autowired
    private TopicExchange telemetryExchange;

    @Test
    void publishesTelemetryForEveryVehicleOnContractRoutingKey() {
        Queue queue = new Queue("simulator-it.telemetry", true); // RabbitMQ 4: transient non-exclusive queues are deprecated
        admin.declareQueue(queue);
        admin.declareBinding(BindingBuilder.bind(queue).to(telemetryExchange).with("vehicle.*.telemetry"));

        simulator.tick();

        int expected = simulator.fleet().size();
        for (int i = 0; i < expected; i++) {
            Message message = rabbitTemplate.receive(queue.getName(), 5000);
            assertThat(message).as("message %d of %d", i + 1, expected).isNotNull();
            assertThat(message.getMessageProperties().getContentType()).isEqualTo("application/json");

            JsonNode body = json.readTree(new String(message.getBody(), StandardCharsets.UTF_8));
            String code = body.get("vehicleCode").asString();
            assertThat(code).isNotBlank();
            assertThat(message.getMessageProperties().getReceivedRoutingKey())
                    .isEqualTo("vehicle." + code + ".telemetry");
            assertThat(body.get("batteryLevel").asInt()).isBetween(0, 100);
            assertThat(body.get("lockState").asString()).isIn("LOCKED", "UNLOCKED");
            assertThat(Instant.parse(body.get("timestamp").asString())).isNotNull();
            assertThat(body.has("hubCode")).isTrue();
            assertThat(body.has("fault")).isTrue();
        }
    }
}
