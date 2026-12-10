package pt.ua.coastline.simulator;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.RestClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.rabbitmq.RabbitMQContainer;

/** CL-159: the health check Docker Compose runs reports the simulator and its broker connection. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "sim.interval-ms=3600000")
@Testcontainers
class SimulatorHealthIT {

    private static final ParameterizedTypeReference<Map<String, Object>> JSON_OBJECT = new ParameterizedTypeReference<>() { };

    @Container
    @ServiceConnection
    static RabbitMQContainer rabbit = new RabbitMQContainer("rabbitmq:4-management");

    @Value("${local.server.port}")
    private int port;

    private RestClient client() {
        return RestClient.create("http://localhost:" + port);
    }

    @Test
    void healthIsUpWhileTheBrokerIsReachable() {
        Map<String, Object> health = client().get().uri("/actuator/health").retrieve().body(JSON_OBJECT);

        assertThat(health).containsEntry("status", "UP");
    }

    @Test
    @SuppressWarnings("unchecked")
    void infoNamesTheSimulatorBuild() {
        Map<String, Object> info = client().get().uri("/actuator/info").retrieve().body(JSON_OBJECT);

        assertThat((Map<String, Object>) info.get("app")).containsEntry("name", "CoastLine fleet simulator");
        assertThat((Map<String, Object>) info.get("build")).containsKeys("version", "time");
    }

    @Test
    void onlyHealthAndInfoAreExposed() {
        HttpStatusCode status = client().get().uri("/actuator/env")
                .exchange((request, response) -> response.getStatusCode());

        assertThat(status.value()).isEqualTo(404);
    }
}
