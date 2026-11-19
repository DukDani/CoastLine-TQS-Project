package pt.ua.coastline.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestClient;
import pt.ua.coastline.telemetry.domain.TelemetryHandler;
import pt.ua.coastline.telemetry.domain.TelemetryReading;
import pt.ua.coastline.vehicle.VehicleDto;
import pt.ua.coastline.vehicle.VehicleRepository;

public class FleetSteps {

    @Autowired
    private VehicleRepository repository;

    @Autowired
    private TelemetryHandler telemetryHandler;

    @Value("${local.server.port}")
    private int port;

    private List<VehicleDto> fleet;

    @Given("the fleet has {int} registered vehicles")
    public void theFleetHasRegisteredVehicles(int count) {
        assertThat(repository.count()).isEqualTo(count);
    }

    @When("vehicle {string} reports a battery level of {int}%")
    public void vehicleReportsBatteryLevel(String code, int battery) {
        telemetryHandler.handle(new TelemetryReading(code, Instant.now(), battery, true, null, null, null, null));
    }

    @When("the operator opens the fleet overview")
    public void theOperatorOpensTheFleetOverview() {
        VehicleDto[] body = RestClient.create("http://localhost:" + port)
                .get().uri("/api/vehicles")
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
