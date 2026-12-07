package pt.ua.coastline.maintenance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pt.ua.coastline.identity.AppUser;
import pt.ua.coastline.identity.AppUserRepository;
import pt.ua.coastline.identity.Role;
import pt.ua.coastline.vehicle.Vehicle;
import pt.ua.coastline.vehicle.VehicleNotFoundException;
import pt.ua.coastline.vehicle.VehicleRepository;
import pt.ua.coastline.vehicle.VehicleStatus;
import pt.ua.coastline.vehicle.VehicleType;

@ExtendWith(MockitoExtension.class)
class MaintenanceTicketServiceTest {

    private static final Instant NOW = Instant.parse("2026-07-01T10:00:00Z");
    private static final String OPERATOR = "operator@example.com";
    private static final String TECHNICIAN = "tech@example.com";

    @Mock private MaintenanceTicketRepository tickets;
    @Mock private VehicleRepository vehicles;
    @Mock private AppUserRepository users;

    private MaintenanceTicketService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW, ZoneId.of("Europe/Lisbon"));
        service = new MaintenanceTicketService(tickets, vehicles, users,
                new MaintenanceSlaPolicy(clock, "--06-15", "--09-15"), clock);
    }

    @Test
    void opensTicketWithHighSeasonSlaAndMovesAvailableVehicleIntoMaintenance() {
        stubTechnicianAndTicketSave();
        Vehicle vehicle = vehicle(VehicleStatus.AVAILABLE);
        when(vehicles.findByCodeForUpdate("ES-001")).thenReturn(Optional.of(vehicle));

        MaintenanceTicketDto result = service.openTicket(OPERATOR, request());

        assertThat(result.slaSeason()).isEqualTo(MaintenanceSlaSeason.HIGH);
        assertThat(result.slaHours()).isEqualTo(4);
        assertThat(result.deadlineAt()).isEqualTo(NOW.plusSeconds(4 * 3600L));
        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.MAINTENANCE);
        assertThat(vehicle.isLocked()).isTrue();
        verify(vehicles).recordStatusChange("ES-001", "AVAILABLE", "MAINTENANCE", "TRANSITION", NOW);
    }

    @Test
    void anInUseVehicleIsNotInterrupted() {
        stubTechnician();
        Vehicle vehicle = vehicle(VehicleStatus.IN_USE);
        when(vehicles.findByCodeForUpdate("ES-001")).thenReturn(Optional.of(vehicle));

        assertThatThrownBy(() -> service.openTicket(OPERATOR, request()))
                .isInstanceOf(InvalidMaintenanceVehicleStateException.class);

        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.IN_USE);
        verify(tickets, never()).save(any());
        verify(vehicles, never()).recordStatusChange(any(), any(), any(), any(), any());
    }

    @Test
    void aVehicleAlreadyInMaintenanceKeepsItsStatus() {
        stubTechnicianAndTicketSave();
        Vehicle vehicle = vehicle(VehicleStatus.MAINTENANCE);
        when(vehicles.findByCodeForUpdate("ES-001")).thenReturn(Optional.of(vehicle));

        assertThat(service.openTicket(OPERATOR, request()).slaHours()).isEqualTo(4);

        verify(vehicles, never()).recordStatusChange(any(), any(), any(), any(), any());
    }

    @Test
    void unknownVehicleIsRejected() {
        when(vehicles.findByCodeForUpdate("ES-001")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.openTicket(OPERATOR, request())).isInstanceOf(VehicleNotFoundException.class);
    }

    @Test
    void unknownTechnicianIsRejected() {
        when(vehicles.findByCodeForUpdate("ES-001")).thenReturn(Optional.of(vehicle(VehicleStatus.AVAILABLE)));
        when(users.findByEmail(TECHNICIAN)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.openTicket(OPERATOR, request()))
                .isInstanceOf(MaintenanceTechnicianNotFoundException.class);
        verify(tickets, never()).save(any());
    }

    @Test
    void nonTechnicianCannotBeAssigned() {
        when(vehicles.findByCodeForUpdate("ES-001")).thenReturn(Optional.of(vehicle(VehicleStatus.AVAILABLE)));
        when(users.findByEmail(TECHNICIAN)).thenReturn(Optional.of(
                new AppUser(TECHNICIAN, "unused", LocalDate.of(1990, 1, 1), Role.OPERATOR)));

        assertThatThrownBy(() -> service.openTicket(OPERATOR, request()))
                .isInstanceOf(MaintenanceTechnicianNotFoundException.class);
        verify(tickets, never()).save(any());
    }

    @Test
    void listsTicketsForTechniciansAndAllTicketsForOperators() {
        MaintenanceTicket ticket = ticket(TECHNICIAN);
        when(tickets.findByTechnicianEmailOrderByDeadlineAtAscIdAsc(TECHNICIAN)).thenReturn(java.util.List.of(ticket));
        when(tickets.findAllByOrderByDeadlineAtAscIdAsc()).thenReturn(java.util.List.of(ticket));

        assertThat(service.listTickets(" TECH@example.com ", Role.TECHNICIAN))
                .extracting(MaintenanceTicketDto::technicianEmail).containsExactly(TECHNICIAN);
        assertThat(service.listTickets(OPERATOR, Role.OPERATOR)).hasSize(1);
        verify(tickets).findByTechnicianEmailOrderByDeadlineAtAscIdAsc(TECHNICIAN);
        verify(tickets).findAllByOrderByDeadlineAtAscIdAsc();
    }

    @Test
    void listsOnlyTechnicianAccounts() {
        AppUser technician = new AppUser(TECHNICIAN, "unused", LocalDate.of(1990, 1, 1), Role.TECHNICIAN);
        when(users.findByRoleOrderByEmailAsc(Role.TECHNICIAN)).thenReturn(java.util.List.of(technician));

        assertThat(service.listTechnicians()).containsExactly(new MaintenanceTechnicianDto(TECHNICIAN));
    }

    @Test
    void assignedTechnicianCanCompleteTicketAndReturnVehicleToService() {
        MaintenanceTicket ticket = ticket("tech@example.com");
        Vehicle vehicle = vehicle(VehicleStatus.MAINTENANCE);
        when(tickets.findByIdForUpdate(7L)).thenReturn(Optional.of(ticket));
        when(vehicles.findByCodeForUpdate("ES-001")).thenReturn(Optional.of(vehicle));

        MaintenanceTicketDto result = service.completeTicket(7L, TECHNICIAN, Role.TECHNICIAN);

        assertThat(result.status()).isEqualTo(MaintenanceTicketStatus.CLOSED);
        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
        verify(vehicles).recordStatusChange("ES-001", "MAINTENANCE", "AVAILABLE", "TRANSITION", NOW);
    }

    @Test
    void anotherTechnicianCannotCompleteTheTicket() {
        when(tickets.findByIdForUpdate(7L)).thenReturn(Optional.of(ticket("assigned@example.com")));

        assertThatThrownBy(() -> service.completeTicket(7L, TECHNICIAN, Role.TECHNICIAN))
                .isInstanceOf(MaintenanceTicketNotAssignedException.class);

        verify(vehicles, never()).findByCodeForUpdate(any());
    }

    @Test
    void completingMissingTicketIsRejected() {
        when(tickets.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.completeTicket(99L, TECHNICIAN, Role.TECHNICIAN))
                .isInstanceOf(MaintenanceTicketNotFoundException.class);
    }

    @Test
    void alreadyClosedTicketCannotBeCompletedAgain() {
        MaintenanceTicket closed = ticket(TECHNICIAN);
        closed.complete();
        when(tickets.findByIdForUpdate(7L)).thenReturn(Optional.of(closed));

        assertThatThrownBy(() -> service.completeTicket(7L, TECHNICIAN, Role.TECHNICIAN))
                .isInstanceOf(MaintenanceTicketAlreadyClosedException.class);
        verify(vehicles, never()).findByCodeForUpdate(any());
    }

    @Test
    void missingVehiclePreventsTicketCompletion() {
        when(tickets.findByIdForUpdate(7L)).thenReturn(Optional.of(ticket(TECHNICIAN)));
        when(vehicles.findByCodeForUpdate("ES-001")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.completeTicket(7L, TECHNICIAN, Role.TECHNICIAN))
                .isInstanceOf(VehicleNotFoundException.class);
    }

    @Test
    void closingTicketForRetiredVehicleDoesNotChangeItsStatus() {
        MaintenanceTicket ticket = ticket(TECHNICIAN);
        Vehicle retired = vehicle(VehicleStatus.RETIRED);
        when(tickets.findByIdForUpdate(7L)).thenReturn(Optional.of(ticket));
        when(vehicles.findByCodeForUpdate("ES-001")).thenReturn(Optional.of(retired));

        assertThat(service.completeTicket(7L, OPERATOR, Role.OPERATOR).status())
                .isEqualTo(MaintenanceTicketStatus.CLOSED);
        assertThat(retired.getStatus()).isEqualTo(VehicleStatus.RETIRED);
        verify(vehicles, never()).recordStatusChange(any(), any(), any(), any(), any());
    }

    private static Vehicle vehicle(VehicleStatus status) {
        Vehicle vehicle = new Vehicle("ES-001", VehicleType.E_BIKE, "HUB-TEST");
        vehicle.setStatus(status);
        return vehicle;
    }

    private static MaintenanceTicketRequest request() {
        return new MaintenanceTicketRequest("ES-001", TECHNICIAN, "Brake inspection");
    }

    private static MaintenanceTicket ticket(String assignedEmail) {
        return new MaintenanceTicket("ES-001", "Brake inspection", OPERATOR, assignedEmail,
                MaintenanceSlaSeason.HIGH, 4, NOW, NOW.plusSeconds(4 * 3600L));
    }

    private void stubTechnicianAndTicketSave() {
        stubTechnician();
        when(tickets.save(any(MaintenanceTicket.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private void stubTechnician() {
        when(users.findByEmail(TECHNICIAN)).thenReturn(Optional.of(
                new AppUser(TECHNICIAN, "unused", LocalDate.of(1990, 1, 1), Role.TECHNICIAN)));
    }
}
