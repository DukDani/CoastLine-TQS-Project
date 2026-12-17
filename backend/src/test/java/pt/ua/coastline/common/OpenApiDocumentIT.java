package pt.ua.coastline.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.RestClient;
import pt.ua.coastline.TestcontainersConfiguration;

/** CL-92: the generated OpenAPI document that Swagger UI shows describes the API and every endpoint. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class OpenApiDocumentIT {

    private static final ParameterizedTypeReference<Map<String, Object>> JSON_OBJECT = new ParameterizedTypeReference<>() { };
    private static final List<String> HTTP_METHODS = List.of("get", "post", "put", "patch", "delete");

    @Value("${local.server.port}")
    private int port;

    private Map<String, Object> document;

    @BeforeEach
    void fetchDocument() {
        document = RestClient.create("http://localhost:" + port).get()
                .uri("/v3/api-docs")
                .retrieve()
                .body(JSON_OBJECT);
    }

    @Test
    void describesTheApi() {
        assertThat(map(document, "info")).containsEntry("title", "CoastLine API").containsKey("description");
    }

    @Test
    void everyApiOperationHasASummaryADescriptionAndATag() {
        List<Map<String, Object>> operations = apiOperations();

        assertThat(operations).hasSizeGreaterThanOrEqualTo(16);
        assertThat(operations).allSatisfy(operation -> {
            assertThat(operation.get("summary")).as(operation.get("operationId") + " summary").isNotNull();
            assertThat(operation.get("description")).as(operation.get("operationId") + " description").isNotNull();
            assertThat(operation.get("tags")).as(operation.get("operationId") + " tags").isNotNull();
        });
    }

    @Test
    void protectedOperationsAskForTheBearerTokenAndPublicOnesDoNot() {
        assertThat(map(map(map(document, "components"), "securitySchemes"), "bearerAuth"))
                .containsEntry("type", "http")
                .containsEntry("scheme", "bearer")
                .containsEntry("bearerFormat", "JWT");

        List<String> protectedOperations = List.of(
                "get /api/bookings", "post /api/bookings", "post /api/bookings/{id}/unlock",
                "get /api/trips", "post /api/trips", "post /api/trips/{id}/end", "get /api/trips/{id}", "get /api/dashboard",
                "get /api/hubs", "post /api/hubs", "post /api/vehicles", "put /api/vehicles/{code}/status",
                "get /api/kpis", "get /api/admin/users", "put /api/admin/users/{email}/role",
                "get /api/vehicles", "get /api/fleet/status", "get /api/passes", "post /api/passes",
                "get /api/maintenance/technicians", "get /api/maintenance/tickets", "post /api/maintenance/tickets",
                "patch /api/maintenance/tickets/{id}/complete",
                "get /api/seasons/periods", "post /api/seasons/periods", "put /api/seasons/periods/{id}",
                "delete /api/seasons/periods/{id}", "get /api/zones", "post /api/zones", "put /api/zones/{code}",
                "put /api/zones/{zoneCode}/hubs/{hubCode}", "delete /api/zones/{zoneCode}/hubs/{hubCode}",
                "put /api/zones/{code}/speed-limit", "put /api/rules");
        assertThat(protectedOperations).allSatisfy(operation ->
                assertThat(operation(operation).get("security")).as(operation)
                        .isEqualTo(List.of(Map.of("bearerAuth", List.of()))));

        assertThat(List.of("post /api/auth/signup", "post /api/auth/login", "get /api/vehicles/available",
                "get /api/passes/offers", "get /api/rules")).allSatisfy(operation ->
                assertThat(operation(operation)).as(operation).doesNotContainKey("security"));
    }

    /** {@code "post /api/trips"} to the operation object of that method and path. */
    private Map<String, Object> operation(String methodAndPath) {
        String[] parts = methodAndPath.split(" ", 2);
        return map(map(map(document, "paths"), parts[1]), parts[0]);
    }

    private List<Map<String, Object>> apiOperations() {
        List<Map<String, Object>> operations = new ArrayList<>();
        map(document, "paths").forEach((path, item) -> {
            if (path.startsWith("/api/")) {
                @SuppressWarnings("unchecked")
                Map<String, Object> methods = (Map<String, Object>) item;
                HTTP_METHODS.stream().filter(methods::containsKey).forEach(method -> operations.add(map(methods, method)));
            }
        });
        return operations;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Map<String, Object> parent, String key) {
        assertThat(parent).as("has " + key).containsKey(key);
        return (Map<String, Object>) parent.get(key);
    }
}
