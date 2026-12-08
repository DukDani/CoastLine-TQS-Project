package pt.ua.coastline.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import pt.ua.coastline.identity.AppUser;
import pt.ua.coastline.identity.AppUserRepository;
import pt.ua.coastline.identity.Role;
import pt.ua.coastline.identity.TokenService;
import pt.ua.coastline.maintenance.MaintenanceTicketDto;
import pt.ua.coastline.maintenance.MaintenanceTicketRepository;
import pt.ua.coastline.vehicle.Vehicle;
import pt.ua.coastline.vehicle.VehicleRepository;
import pt.ua.coastline.vehicle.VehicleStatus;
import pt.ua.coastline.vehicle.VehicleType;

public class MaintenanceTicketSteps {

    @Autowired private VehicleRepository vehicles;
    @Autowired private AppUserRepository users;
    @Autowired private MaintenanceTicketRepository tickets;
    @Autowired private TokenService tokens;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private MutableMaintenanceClock maintenanceClock;
    @Value("${local.server.port}") private int port;

    private final List<String> vehicleCodes = new ArrayList<>();
    private int responseStatus;
    private MaintenanceTicketDto response;

    @After
    public void cleanUp() {
        for (String code : vehicleCodes) {
            tickets.deleteAll(tickets.findByVehicleCode(code));
            jdbc.update("DELETE FROM vehicle_status_history WHERE vehicle_code = ?", code);
            vehicles.findByCode(code).ifPresent(vehicles::delete);
        }
        users.findByEmail("cl51.tech@example.com").ifPresent(users::delete);
        vehicleCodes.clear();
        response = null;
        maintenanceClock.setInstant(Instant.now());
    }

    @Given("the maintenance clock is set to {string}")
    public void maintenanceClockIsSetTo(String instant) {
        maintenanceClock.setInstant(Instant.parse(instant));
    }

    @Given("maintenance vehicle {string} is {string} and technician {string} exists")
    public void vehicleAndTechnician(String code, String state, String email) {
        Vehicle vehicle = new Vehicle(code, VehicleType.E_BIKE, "HUB-TEST");
        vehicle.setStatus(VehicleStatus.valueOf(state));
        vehicles.save(vehicle);
        vehicleCodes.add(code);
        users.save(new AppUser(email, "not-used", LocalDate.of(1990, 1, 1), Role.TECHNICIAN));
    }

    @When("the operator opens a maintenance ticket for {string} assigned to {string}")
    public void openTicket(String code, String technician) {
        String operator = "cl51.operator@example.com";
        AppUser operatorUser = new AppUser(operator, "not-used", LocalDate.of(1990, 1, 1), Role.OPERATOR);
        String body = "{\"vehicleCode\":\"" + code + "\",\"technicianEmail\":\"" + technician
                + "\",\"description\":\"Inspection\"}";
        responseStatus = RestClient.create("http://localhost:" + port).post().uri("/api/maintenance/tickets")
                .headers(headers -> headers.setBearerAuth(tokens.issue(operatorUser).accessToken()))
                .contentType(MediaType.APPLICATION_JSON).body(body)
                .exchange((request, result) -> {
                    responseStatus = result.getStatusCode().value();
                    if (result.getStatusCode().is2xxSuccessful()) {
                        response = result.bodyTo(MaintenanceTicketDto.class);
                    }
                    return responseStatus;
                });
    }

    @Then("the maintenance ticket is created with a {int} hour SLA and a matching deadline")
    public void ticketCreated(int hours) {
        assertThat(responseStatus).isEqualTo(201);
        assertThat(response).isNotNull();
        assertThat(response.slaHours()).isEqualTo(hours);
        assertThat(response.deadlineAt()).isEqualTo(response.openedAt().plusSeconds(hours * 3600L));
        assertThat(response.technicianEmail()).isEqualTo("cl51.tech@example.com");
    }

    @Then("the maintenance ticket request is refused with status {int}")
    public void requestRefused(int status) {
        assertThat(responseStatus).isEqualTo(status);
    }

    @Then("maintenance vehicle {string} is in state {string}")
    public void vehicleState(String code, String state) {
        assertThat(vehicles.findByCode(code)).isPresent()
                .get().extracting(Vehicle::getStatus).isEqualTo(VehicleStatus.valueOf(state));
    }
}
