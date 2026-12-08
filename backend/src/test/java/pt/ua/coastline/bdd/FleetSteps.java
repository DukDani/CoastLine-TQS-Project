package pt.ua.coastline.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.cucumber.java.After;
import java.util.ArrayList;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestClient;
import pt.ua.coastline.telemetry.domain.TelemetryHandler;
import pt.ua.coastline.telemetry.domain.TelemetryReading;
import pt.ua.coastline.identity.AppUser;
import pt.ua.coastline.identity.Role;
import pt.ua.coastline.identity.TokenService;
import pt.ua.coastline.vehicle.Vehicle;
import pt.ua.coastline.vehicle.VehicleDto;
import pt.ua.coastline.vehicle.VehicleRepository;
import pt.ua.coastline.vehicle.VehicleStatus;
import pt.ua.coastline.vehicle.VehicleType;

public class FleetSteps {

    @Autowired
    private VehicleRepository repository;

    @Autowired
    private TelemetryHandler telemetryHandler;

    @Autowired
    private TokenService tokens;

    @Value("${local.server.port}")
    private int port;

    private List<VehicleDto> fleet;
    private final List<String> createdCodes = new ArrayList<>();

    @After
    public void removeCreatedVehicles() {
        createdCodes.forEach(code -> repository.findByCode(code).ifPresent(repository::delete));
        createdCodes.clear();
    }

    @Given("the fleet has {int} registered vehicles")
    public void theFleetHasRegisteredVehicles(int count) {
        assertThat(repository.count()).isEqualTo(count);
    }

    @When("vehicle {string} reports a battery level of {int}%")
    public void vehicleReportsBatteryLevel(String code, int battery) {
        telemetryHandler.handle(new TelemetryReading(code, Instant.now(), battery, true, null, null, null, null));
    }

    @Given("vehicle {string} is registered with status {string}")
    public void vehicleIsRegisteredWithStatus(String code, String status) {
        Vehicle vehicle = new Vehicle(code, VehicleType.E_BIKE, "HUB-TESTE");
        vehicle.setStatus(VehicleStatus.valueOf(status));
        repository.save(vehicle);
        createdCodes.add(code);
    }

    @When("vehicle {string} reports a fault {string}")
    public void vehicleReportsFault(String code, String fault) {
        telemetryHandler.handle(new TelemetryReading(code, Instant.now(), 90, true, null, null, null, fault));
    }

    @Then("vehicle {string} has status {string}")
    public void vehicleHasStatus(String code, String status) {
        assertThat(repository.findByCode(code)).isPresent()
                .get().extracting(vehicle -> vehicle.getStatus().name()).isEqualTo(status);
    }

    @When("the operator opens the fleet overview")
    public void theOperatorOpensTheFleetOverview() {
        VehicleDto[] body = RestClient.create("http://localhost:" + port)
                .get().uri("/api/vehicles")
                .headers(headers -> headers.setBearerAuth(tokens.issue(new AppUser(
                        "fleet.operator@example.com", "not-used", java.time.LocalDate.of(1990, 1, 1), Role.OPERATOR))
                        .accessToken()))
                .retrieve()
                .body(VehicleDto[].class);
        fleet = Arrays.asList(body);
    }

    @Then("the overview lists {int} vehicles")
    public void theOverviewListsVehicles(int count) {
        assertThat(fleet).hasSize(count);
    }

    @Then("vehicle {string} is shown with battery {int}% and status {string}")
    public void vehicleIsShownWith(String code, int battery, String status) {
        assertThat(fleet)
                .filteredOn(v -> v.code().equals(code))
                .singleElement()
                .satisfies(v -> {
                    assertThat(v.batteryLevel()).isEqualTo(battery);
                    assertThat(v.status().name()).isEqualTo(status);
                });
    }
}
