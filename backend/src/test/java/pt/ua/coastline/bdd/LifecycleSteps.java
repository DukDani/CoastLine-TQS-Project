package pt.ua.coastline.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import pt.ua.coastline.identity.AppUser;
import pt.ua.coastline.identity.Role;
import pt.ua.coastline.identity.TokenService;
import pt.ua.coastline.vehicle.Vehicle;
import pt.ua.coastline.vehicle.VehicleRepository;
import pt.ua.coastline.vehicle.VehicleStatus;
import pt.ua.coastline.vehicle.VehicleType;

/**
 * Steps for vehicle_lifecycle.feature (CL-50). Vehicles created here are removed after each scenario.
 * Changing a state is an operator action (US1.2), so "the operator" sends an operator's access token.
 */
public class LifecycleSteps {

    @Autowired
    private VehicleRepository repository;

    @Autowired
    private TokenService tokens;

    @Value("${local.server.port}")
    private int port;

    private final List<String> createdCodes = new ArrayList<>();
    private int httpStatus;

    @After
    public void removeCreatedVehicles() {
        createdCodes.forEach(code -> repository.findByCode(code).ifPresent(repository::delete));
        createdCodes.clear();
    }

    @Given("vehicle {string} is in state {word}")
    public void vehicleIsInState(String code, String state) {
        Vehicle vehicle = new Vehicle(code, VehicleType.E_BIKE, "HUB-TESTE");
        vehicle.setStatus(VehicleStatus.valueOf(state));
        repository.save(vehicle);
        createdCodes.add(code);
    }

    @When("the operator changes vehicle {string} to state {word}")
    public void theOperatorChangesVehicleToState(String code, String state) {
        changeStatus(code, state, operatorToken());
    }

    /**
     * Also used by RoleSteps (user_roles.feature, CL-40) with a token from a real login, or none ({@code null}),
     * so "the change is accepted" checks the same response. Returns the HTTP status.
     */
    int changeStatus(String code, String state, String accessToken) {
        httpStatus = RestClient.create("http://localhost:" + port)
                .put()
                .uri("/api/vehicles/{code}/status", code)
                .headers(headers -> {
                    if (accessToken != null) {
                        headers.setBearerAuth(accessToken);
                    }
                })
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"status\":\"" + state + "\"}")
                .exchange((request, response) -> response.getStatusCode().value());
        return httpStatus;
    }

    /** Who logs in is covered by user_roles.feature (CL-40); here only the role in the token matters. */
    private String operatorToken() {
        AppUser operator = new AppUser("operador.ciclo@example.com", "not-used", LocalDate.of(1990, 1, 1), Role.OPERATOR);
        return tokens.issue(operator).accessToken();
    }

    @Then("the change is accepted")
    public void theChangeIsAccepted() {
        assertThat(httpStatus).isEqualTo(200);
    }

    @Then("the change is refused because the transition is not allowed")
    public void theChangeIsRefusedBecauseTheTransitionIsNotAllowed() {
        assertThat(httpStatus).isEqualTo(409);
    }

    @Then("the change is refused because the vehicle does not exist")
    public void theChangeIsRefusedBecauseTheVehicleDoesNotExist() {
        assertThat(httpStatus).isEqualTo(404);
    }

    @Then("vehicle {string} should be in state {word}")
    public void vehicleShouldBeInState(String code, String state) {
        Vehicle vehicle = repository.findByCode(code).orElseThrow();
        assertThat(vehicle.getStatus().name()).isEqualTo(state);
    }
}
