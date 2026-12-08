package pt.ua.coastline.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import pt.ua.coastline.identity.AppUser;
import pt.ua.coastline.identity.AppUserRepository;
import pt.ua.coastline.identity.Role;
import pt.ua.coastline.identity.TokenService;
import pt.ua.coastline.maintenance.MaintenanceTicketDto;
import pt.ua.coastline.maintenance.MaintenanceTicketRepository;
import pt.ua.coastline.maintenance.MaintenanceTicket;
import pt.ua.coastline.maintenance.MaintenanceSlaSeason;
import pt.ua.coastline.maintenance.MaintenanceTicketStatus;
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
    private List<MaintenanceTicketDto> ticketList;
    private String activeTicketVehicle;

    @After
    public void cleanUp() {
        for (String code : vehicleCodes) {
            tickets.deleteAll(tickets.findByVehicleCode(code));
            jdbc.update("DELETE FROM vehicle_status_history WHERE vehicle_code = ?", code);
            vehicles.findByCode(code).ifPresent(vehicles::delete);
        }
        users.findByEmail("cl51.tech@example.com").ifPresent(users::delete);
        users.findByEmail("cl52.tech@example.com").ifPresent(users::delete);
        users.findByEmail("cl52.other@example.com").ifPresent(users::delete);
        vehicleCodes.clear();
        response = null;
        ticketList = null;
        activeTicketVehicle = null;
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

    @Given("maintenance tickets exist for two technicians with different deadlines")
    public void ticketsExistForTwoTechnicians() {
        Instant openedAt = Instant.parse("2026-07-01T10:00:00Z");
        saveTicket("CL52-LATE", "cl52.tech@example.com", openedAt.plus(Duration.ofHours(4)));
        saveTicket("CL52-SOON", "cl52.tech@example.com", openedAt.plus(Duration.ofHours(2)));
        saveTicket("CL52-OTHER", "cl52.other@example.com", openedAt.plus(Duration.ofMinutes(30)));
        account("cl52.other@example.com", Role.TECHNICIAN);
    }

    @When("the technician requests their maintenance tickets")
    public void technicianRequestsTickets() {
        AppUser technician = account("cl52.tech@example.com", Role.TECHNICIAN);
        ticketList = RestClient.create("http://localhost:" + port).get().uri("/api/maintenance/tickets")
                .headers(headers -> headers.setBearerAuth(tokens.issue(technician).accessToken()))
                .retrieve().body(new ParameterizedTypeReference<List<MaintenanceTicketDto>>() {});
    }

    @Then("only their assigned tickets are returned in deadline order")
    public void assignedTicketsAreDeadlineOrdered() {
        assertThat(ticketList).extracting(MaintenanceTicketDto::vehicleCode)
                .containsExactly("CL52-SOON", "CL52-LATE");
    }

    @Given("an overdue maintenance ticket is assigned to {string} for vehicle {string}")
    public void overdueTicketForVehicle(String technician, String code) {
        createMaintenanceVehicle(code, VehicleStatus.MAINTENANCE);
        saveTicket(code, technician, maintenanceClock.instant().minus(Duration.ofHours(1)));
        activeTicketVehicle = code;
    }

    @Given("two open tickets are assigned to technicians for maintenance vehicle {string}")
    public void twoTicketsForMaintenanceVehicle(String code) {
        createMaintenanceVehicle(code, VehicleStatus.MAINTENANCE);
        Instant deadline = maintenanceClock.instant().plus(Duration.ofHours(1));
        saveTicket(code, "cl52.tech@example.com", deadline);
        saveTicket(code, "cl52.other@example.com", deadline.plusSeconds(60));
        account("cl52.other@example.com", Role.TECHNICIAN);
        activeTicketVehicle = code;
    }

    @Given("an open maintenance ticket is assigned to {string} for retired vehicle {string}")
    public void openTicketForRetiredVehicle(String technician, String code) {
        createMaintenanceVehicle(code, VehicleStatus.RETIRED);
        saveTicket(code, technician, maintenanceClock.instant().plus(Duration.ofHours(1)));
        activeTicketVehicle = code;
    }

    @When("the assigned technician closes the maintenance ticket")
    public void assignedTechnicianClosesTicket() {
        AppUser technician = account("cl52.tech@example.com", Role.TECHNICIAN);
        MaintenanceTicket selected = tickets.findByTechnicianEmailOrderByDeadlineAtAscIdAsc(technician.getEmail())
                .stream().filter(ticket -> ticket.getVehicleCode().equals(activeTicketVehicle))
                .findFirst().orElseThrow();
        response = RestClient.create("http://localhost:" + port)
                .patch().uri("/api/maintenance/tickets/{id}/complete", selected.getId())
                .headers(headers -> headers.setBearerAuth(tokens.issue(technician).accessToken()))
                .retrieve().body(MaintenanceTicketDto.class);
    }

    @Then("the ticket is closed and the SLA breach is recorded")
    public void ticketIsClosedWithSlaBreach() {
        assertThat(response.status()).isEqualTo(MaintenanceTicketStatus.CLOSED);
        assertThat(response.closedAt()).isNotNull().isAfter(response.deadlineAt());
        assertThat(response.slaBreached()).isTrue();
    }

    @Then("maintenance vehicle {string} remains in state {string}")
    public void maintenanceVehicleRemains(String code, String state) {
        assertThat(vehicles.findByCode(code)).isPresent()
                .get().extracting(Vehicle::getStatus).isEqualTo(VehicleStatus.valueOf(state));
    }

    @Then("maintenance vehicle {string} has no fault")
    public void maintenanceVehicleHasNoFault(String code) {
        assertThat(vehicles.findByCode(code)).isPresent().get().extracting(Vehicle::getFault).isNull();
    }

    private void saveTicket(String code, String technicianEmail, Instant deadlineAt) {
        Instant openedAt = deadlineAt.minus(Duration.ofHours(4));
        tickets.saveAndFlush(new MaintenanceTicket(code, "Inspection", "cl52.operator@example.com", technicianEmail,
                MaintenanceSlaSeason.HIGH, 4, openedAt, deadlineAt));
        vehicleCodes.add(code);
    }

    private void createMaintenanceVehicle(String code, VehicleStatus status) {
        Vehicle vehicle = new Vehicle(code, VehicleType.E_BIKE, "HUB-TEST");
        vehicle.setStatus(status);
        vehicle.setFault("brake issue");
        vehicles.saveAndFlush(vehicle);
        vehicleCodes.add(code);
    }

    private AppUser account(String email, Role role) {
        return users.findByEmail(email).orElseGet(() -> users.save(
                new AppUser(email, "not-used", LocalDate.of(1990, 1, 1), role)));
    }
}
