package pt.ua.coastline.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestClient;
import pt.ua.coastline.vehicle.Vehicle;
import pt.ua.coastline.vehicle.ReservableVehicleDto;
import pt.ua.coastline.vehicle.VehicleRepository;
import pt.ua.coastline.vehicle.VehicleStatus;
import pt.ua.coastline.vehicle.VehicleType;

/** Steps for vehicle_availability.feature (CL-43). Vehicles created here are removed after each scenario. */
public class AvailabilitySteps {

    @Autowired
    private VehicleRepository repository;

    @Value("${local.server.port}")
    private int port;

    private final List<String> createdCodes = new ArrayList<>();
    private List<ReservableVehicleDto> offered;

    @After
    public void removeCreatedVehicles() {
        createdCodes.forEach(code -> repository.findByCode(code).ifPresent(repository::delete));
        createdCodes.clear();
    }

    @Given("hub {string} has these vehicles")
    public void hubHasTheseVehicles(String hub, List<Map<String, String>> rows) {
        rows.forEach(row -> createVehicle(
                row.get("code"),
                VehicleType.valueOf(row.get("type")),
                VehicleStatus.valueOf(row.get("status")),
                Integer.parseInt(row.get("battery")),
                hub));
    }

    @Given("vehicle {string} at hub {string} is available with battery {int}%")
    public void vehicleIsAvailableWithBattery(String code, String hub, int battery) {
        createVehicle(code, VehicleType.E_BIKE, VehicleStatus.AVAILABLE, battery, hub);
    }

    @Given("vehicle {string} at hub {string} reports fault {string}")
    public void vehicleReportsFaultForCatalogue(String code, String hub, String fault) {
        Vehicle vehicle = new Vehicle(code, VehicleType.E_BIKE, hub);
        vehicle.setFault(fault);
        repository.save(vehicle);
        createdCodes.add(code);
    }

    @When("the tourist looks for available vehicles at hub {string}")
    public void theTouristLooksAtHub(String hub) {
        offered = fetchAvailable(hub, null);
    }

    @When("the tourist looks for available {string} vehicles at hub {string}")
    public void theTouristLooksAtHubByType(String type, String hub) {
        offered = fetchAvailable(hub, type);
    }

    @Then("the tourist sees the vehicles {string}")
    public void theTouristSeesTheVehicles(String codes) {
        assertThat(offered).extracting(ReservableVehicleDto::code).containsExactly(codes.split(",\\s*"));
    }

    @Then("the tourist sees no vehicles")
    public void theTouristSeesNoVehicles() {
        assertThat(offered).isEmpty();
    }

    @Then("vehicle {string} is offered")
    public void vehicleIsOffered(String code) {
        assertThat(offered).extracting(ReservableVehicleDto::code).contains(code);
    }

    @Then("vehicle {string} is not offered")
    public void vehicleIsNotOffered(String code) {
        assertThat(offered).extracting(ReservableVehicleDto::code).doesNotContain(code);
    }

    private void createVehicle(String code, VehicleType type, VehicleStatus status, int battery, String hub) {
        Vehicle vehicle = new Vehicle(code, type, hub);
        vehicle.setStatus(status);
        vehicle.setBatteryLevel(battery);
        repository.save(vehicle);
        createdCodes.add(code);
    }

    private List<ReservableVehicleDto> fetchAvailable(String hub, String type) {
        ReservableVehicleDto[] body = RestClient.create("http://localhost:" + port)
                .get()
                .uri(uri -> uri.path("/api/vehicles/available")
                        .queryParamIfPresent("hub", Optional.ofNullable(hub))
                        .queryParamIfPresent("type", Optional.ofNullable(type))
                        .build())
                .retrieve()
                .body(ReservableVehicleDto[].class);
        return Arrays.asList(body);
    }
}
