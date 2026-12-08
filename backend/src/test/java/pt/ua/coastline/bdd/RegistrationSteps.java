package pt.ua.coastline.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import pt.ua.coastline.hub.Hub;
import pt.ua.coastline.hub.HubRepository;
import pt.ua.coastline.identity.AppUser;
import pt.ua.coastline.identity.Role;
import pt.ua.coastline.identity.TokenService;
import pt.ua.coastline.vehicle.HubFleetStatusDto;
import pt.ua.coastline.vehicle.VehicleRepository;
import pt.ua.coastline.vehicle.VehicleStatus;

/**
 * Steps for hub_vehicle_registration.feature (CL-49). Hubs and vehicles created by a scenario are removed after it.
 * Vehicles created through "hub ... has these vehicles" are removed by AvailabilitySteps. "The operator" sends an
 * operator token; who logs in is covered by user_roles.feature (CL-40), here only the role in the token matters.
 */
public class RegistrationSteps {

    @Autowired
    private HubRepository hubRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private TokenService tokens;

    @Value("${local.server.port}")
    private int port;

    private final List<String> createdHubCodes = new ArrayList<>();
    private final List<String> createdVehicleCodes = new ArrayList<>();
    private int httpStatus;
    private List<HubFleetStatusDto> fleetStatus;

    @After
    public void removeCreatedData() {
        createdVehicleCodes.forEach(code -> vehicleRepository.findByCode(code).ifPresent(vehicleRepository::delete));
        createdHubCodes.forEach(code -> hubRepository.findByCode(code).ifPresent(hubRepository::delete));
        createdVehicleCodes.clear();
        createdHubCodes.clear();
    }

    @Given("hub {string} is registered")
    public void hubIsRegistered(String code) {
        hubRepository.save(new Hub(code, "Hub " + code, 40.64, -8.65, 20));
        createdHubCodes.add(code);
    }

    @When("the operator registers hub {string} named {string} at position {double}, {double} with capacity {int}")
    public void theOperatorRegistersHub(String code, String name, double latitude, double longitude, int capacity) {
        registerHub(tokenFor(Role.OPERATOR), code, name, latitude, longitude, capacity);
    }

    @When("a {string} registers hub {string} named {string} at position {double}, {double} with capacity {int}")
    public void aRoleRegistersHub(String role, String code, String name, double latitude, double longitude, int capacity) {
        registerHub(tokenFor(Role.valueOf(role)), code, name, latitude, longitude, capacity);
    }

    @When("someone who is not logged in registers hub {string} named {string} at position {double}, {double} with capacity {int}")
    public void someoneNotLoggedInRegistersHub(String code, String name, double latitude, double longitude, int capacity) {
        registerHub(null, code, name, latitude, longitude, capacity);
    }

    @When("the operator registers vehicle {string} of type {string} at hub {string}")
    public void theOperatorRegistersVehicle(String code, String type, String hub) {
        registerVehicle(tokenFor(Role.OPERATOR), code, type, hub);
    }

    @When("a {string} registers vehicle {string} of type {string} at hub {string}")
    public void aRoleRegistersVehicle(String role, String code, String type, String hub) {
        registerVehicle(tokenFor(Role.valueOf(role)), code, type, hub);
    }

    @When("the operator opens the fleet status")
    public void theOperatorOpensTheFleetStatus() {
        HubFleetStatusDto[] body = RestClient.create("http://localhost:" + port)
                .get()
                .uri("/api/fleet/status")
                .headers(headers -> headers.setBearerAuth(tokenFor(Role.OPERATOR)))
                .retrieve()
                .body(HubFleetStatusDto[].class);
        fleetStatus = Arrays.asList(body);
    }

    @Then("the registration is accepted")
    public void theRegistrationIsAccepted() {
        assertThat(httpStatus).isEqualTo(201);
    }

    @Then("the registration is refused because the code already exists")
    public void theRegistrationIsRefusedBecauseTheCodeAlreadyExists() {
        assertThat(httpStatus).isEqualTo(409);
    }

    @Then("the registration needs authentication")
    public void theRegistrationNeedsAuthentication() {
        assertThat(httpStatus).isEqualTo(401);
    }

    @Then("the registration is forbidden")
    public void theRegistrationIsForbidden() {
        assertThat(httpStatus).isEqualTo(403);
    }

    @Then("the registration is refused because the hub does not exist")
    public void theRegistrationIsRefusedBecauseTheHubDoesNotExist() {
        assertThat(httpStatus).isEqualTo(400);
    }

    @Then("hub {string} is stored with capacity {int}")
    public void hubIsStoredWithCapacity(String code, int capacity) {
        assertThat(hubRepository.findByCode(code))
                .hasValueSatisfying(hub -> assertThat(hub.getCapacity()).isEqualTo(capacity));
    }

    @Then("vehicle {string} is registered with state {word}")
    public void vehicleIsRegisteredWithState(String code, String state) {
        assertThat(vehicleRepository.findByCode(code))
                .hasValueSatisfying(vehicle -> assertThat(vehicle.getStatus().name()).isEqualTo(state));
    }

    @Then("hub {string} is not stored")
    public void hubIsNotStored(String code) {
        assertThat(hubRepository.findByCode(code)).isEmpty();
    }

    @Then("vehicle {string} is not stored")
    public void vehicleIsNotStored(String code) {
        assertThat(vehicleRepository.findByCode(code)).isEmpty();
    }

    @Then("the fleet status of hub {string} is")
    public void theFleetStatusOfHubIs(String code, List<Map<String, String>> rows) {
        HubFleetStatusDto hub = fleetStatus.stream()
                .filter(status -> status.code().equals(code))
                .findFirst()
                .orElseThrow();
        rows.forEach(row -> assertThat(hub.vehicles().get(VehicleStatus.valueOf(row.get("state"))))
                .as("vehicles %s at %s", row.get("state"), code)
                .isEqualTo(Integer.parseInt(row.get("vehicles"))));
    }

    private void registerHub(String accessToken, String code, String name, double latitude, double longitude,
            int capacity) {
        httpStatus = post("/api/hubs", "{\"code\":\"" + code + "\",\"name\":\"" + name + "\",\"latitude\":" + latitude
                + ",\"longitude\":" + longitude + ",\"capacity\":" + capacity + "}", accessToken);
        if (httpStatus == 201) {
            createdHubCodes.add(code);
        }
    }

    private void registerVehicle(String accessToken, String code, String type, String hub) {
        httpStatus = post("/api/vehicles",
                "{\"code\":\"" + code + "\",\"type\":\"" + type + "\",\"hubCode\":\"" + hub + "\"}", accessToken);
        if (httpStatus == 201) {
            createdVehicleCodes.add(code);
        }
    }

    private String tokenFor(Role role) {
        AppUser user = new AppUser("registo." + role.name().toLowerCase() + "@example.com", "not-used",
                LocalDate.of(1990, 1, 1), role);
        return tokens.issue(user).accessToken();
    }

    /** {@code accessToken} null sends no Authorization header. */
    private int post(String uri, String json, String accessToken) {
        return RestClient.create("http://localhost:" + port)
                .post()
                .uri(uri)
                .headers(headers -> {
                    if (accessToken != null) {
                        headers.setBearerAuth(accessToken);
                    }
                })
                .contentType(MediaType.APPLICATION_JSON)
                .body(json)
                .exchange((request, response) -> response.getStatusCode().value());
    }
}
