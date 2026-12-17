package pt.ua.coastline.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.micrometer.metrics.test.autoconfigure.AutoConfigureMetrics;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.RestClient;

import pt.ua.coastline.TestcontainersConfiguration;

/**
 * CL-159: the actuator endpoints Docker Compose, nginx and the team rely on answer without a token, and nothing
 * else of the actuator is exposed. Tests turn metrics export off by default; {@code @AutoConfigureMetrics} turns it
 * back on, as in the deployed app.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "GIT_COMMIT=abc1234")
@AutoConfigureMetrics
@Import(TestcontainersConfiguration.class)
class ObservabilityIT {
    @Autowired
    private Environment environment;

    private static final ParameterizedTypeReference<Map<String, Object>> JSON_OBJECT = new ParameterizedTypeReference<>() { };

    @Value("${local.server.port}")
    private int port;

    private RestClient client() {
        return RestClient.create("http://localhost:" + port);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/actuator/health", "/actuator/health/liveness", "/actuator/health/readiness"})
    void healthIsUpWithTheDatabaseAndTheBroker(String path) {
        Map<String, Object> health = client().get().uri(path).retrieve().body(JSON_OBJECT);

        assertThat(health).containsEntry("status", "UP");
    }

    @Test
    @SuppressWarnings("unchecked")
    void infoNamesTheBuildAndTheDeployedCommit() {
        Map<String, Object> info = client().get().uri("/actuator/info").retrieve().body(JSON_OBJECT);

        assertThat((Map<String, Object>) info.get("app"))
                .containsEntry("name", "CoastLine backend")
                .containsEntry("commit", "abc1234");
        assertThat((Map<String, Object>) info.get("build")).containsKeys("version", "time");
    }

    @Test
    void prometheusExposesTheSloHistograms() {
        // a request first, so the request histogram has a sample
        client().get().uri("/api/vehicles/available").retrieve().toBodilessEntity();

        String metrics = client().get().uri("/actuator/prometheus").retrieve().body(String.class);

        assertThat(metrics)
                .contains("http_server_requests_seconds_bucket")
                .contains("jvm_memory_used_bytes")
                .contains("hikaricp_connections_active");
    }

    @Test
    void onlyApprovedActuatorEndpointsAreConfiguredForExposure() {
        assertThat(environment.getProperty("management.endpoints.web.exposure.include"))
                .isEqualTo("health,info,prometheus");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/actuator/env", "/actuator/beans", "/actuator/configprops", "/actuator/heapdump",
            "/actuator/loggers", "/actuator/mappings"})
    void otherActuatorEndpointsAreBlockedForAnonymousRequests(String path) {
        HttpStatusCode status = client().get().uri(path)
                .exchange((request, response) -> response.getStatusCode());

        assertThat(status.value()).isEqualTo(401);
    }
}
