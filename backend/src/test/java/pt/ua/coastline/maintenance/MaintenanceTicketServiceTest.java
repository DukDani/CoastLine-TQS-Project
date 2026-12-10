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
import java.util.List;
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
                new MaintenanceSlaPolicy(new SystemMaintenanceClock(clock), "--06-15", "--09-15"),
                new SystemMaintenanceClock(clock));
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
    void listsOnlyTechnicianAccounts() {
        AppUser technician = new AppUser(TECHNICIAN, "unused", LocalDate.of(1990, 1, 1), Role.TECHNICIAN);
        when(users.findByRoleOrderByEmailAsc(Role.TECHNICIAN)).thenReturn(java.util.List.of(technician));

        assertThat(service.listTechnicians()).containsExactly(new MaintenanceTechnicianDto(TECHNICIAN));
    }

    @Test
    void technicianTicketsAreRequestedInDeadlineOrderUsingNormalizedEmail() {
        when(tickets.findByTechnicianEmailOrderByDeadlineAtAscIdAsc(TECHNICIAN)).thenReturn(List.of());

        assertThat(service.listTicketsForTechnician("  TECH@EXAMPLE.COM ")).isEmpty();

        verify(tickets).findByTechnicianEmailOrderByDeadlineAtAscIdAsc(TECHNICIAN);
    }

    @Test
    void completingOverdueTicketRecordsBreachAndMakesHealthyVehicleAvailable() {
        MaintenanceTicket ticket = ticket("ES-001", NOW.minusSeconds(5 * 3600L));
        Vehicle vehicle = vehicle(VehicleStatus.MAINTENANCE);
        when(tickets.findByIdForUpdate(1L)).thenReturn(Optional.of(ticket));
        when(vehicles.findByCodeForUpdate("ES-001")).thenReturn(Optional.of(vehicle));
        when(tickets.existsByVehicleCodeAndStatus("ES-001", MaintenanceTicketStatus.OPEN)).thenReturn(false);

        MaintenanceTicketDto result = service.completeTicket(1L, TECHNICIAN);

        assertThat(result.status()).isEqualTo(MaintenanceTicketStatus.CLOSED);
        assertThat(result.closedAt()).isEqualTo(NOW);
        assertThat(result.slaBreached()).isTrue();
        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
        assertThat(vehicle.getFault()).isNull();
        assertThat(vehicle.isLocked()).isTrue();
        verify(tickets).flush();
        verify(vehicles).recordStatusChange("ES-001", "MAINTENANCE", "AVAILABLE", "TRANSITION", NOW);
    }

    @Test
    void closingAtDeadlineIsNotAnSlaBreach() {
        MaintenanceTicket ticket = ticket("ES-001", NOW);
        when(tickets.findByIdForUpdate(1L)).thenReturn(Optional.of(ticket));
        when(vehicles.findByCodeForUpdate("ES-001")).thenReturn(Optional.of(vehicle(VehicleStatus.RETIRED)));

        assertThat(service.completeTicket(1L, TECHNICIAN).slaBreached()).isFalse();
    }

    @Test
    void vehicleRemainsInMaintenanceWhenAnotherOpenTicketExists() {
        MaintenanceTicket ticket = ticket("ES-001", NOW.plusSeconds(3600));
        Vehicle vehicle = vehicle(VehicleStatus.MAINTENANCE);
        when(tickets.findByIdForUpdate(1L)).thenReturn(Optional.of(ticket));
        when(vehicles.findByCodeForUpdate("ES-001")).thenReturn(Optional.of(vehicle));
        when(tickets.existsByVehicleCodeAndStatus("ES-001", MaintenanceTicketStatus.OPEN)).thenReturn(true);

        service.completeTicket(1L, TECHNICIAN);

        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.MAINTENANCE);
        assertThat(vehicle.getFault()).isEqualTo("brake sensor fault");
        verify(vehicles, never()).recordStatusChange(any(), any(), any(), any(), any());
    }

    @Test
    void retiredVehicleIsNotChangedWhenTicketCloses() {
        MaintenanceTicket ticket = ticket("ES-001", NOW.plusSeconds(3600));
        Vehicle vehicle = vehicle(VehicleStatus.RETIRED);
        when(tickets.findByIdForUpdate(1L)).thenReturn(Optional.of(ticket));
        when(vehicles.findByCodeForUpdate("ES-001")).thenReturn(Optional.of(vehicle));

        service.completeTicket(1L, TECHNICIAN);

        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.RETIRED);
        verify(tickets, never()).existsByVehicleCodeAndStatus(any(), any());
        verify(vehicles, never()).recordStatusChange(any(), any(), any(), any(), any());
    }

    @Test
    void technicianCannotCloseTicketAssignedToSomeoneElse() {
        when(tickets.findByIdForUpdate(1L)).thenReturn(Optional.of(ticket("ES-001", NOW.plusSeconds(3600))));

        assertThatThrownBy(() -> service.completeTicket(1L, "someone@example.com"))
                .isInstanceOf(MaintenanceTicketNotAssignedException.class);

        verify(vehicles, never()).findByCodeForUpdate(any());
    }

    @Test
    void unknownTicketCannotBeClosed() {
        when(tickets.findByIdForUpdate(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.completeTicket(1L, TECHNICIAN))
                .isInstanceOf(MaintenanceTicketNotFoundException.class);

        verify(vehicles, never()).findByCodeForUpdate(any());
    }

    @Test
    void closedTicketCannotBeCompletedTwice() {
        MaintenanceTicket ticket = ticket("ES-001", NOW.plusSeconds(3600));
        ticket.complete(NOW);
        when(tickets.findByIdForUpdate(1L)).thenReturn(Optional.of(ticket));

        assertThatThrownBy(() -> service.completeTicket(1L, TECHNICIAN))
                .isInstanceOf(MaintenanceTicketAlreadyClosedException.class);

        verify(vehicles, never()).findByCodeForUpdate(any());
    }

    private static MaintenanceTicket ticket(String code, Instant deadline) {
        return new MaintenanceTicket(code, "Brake repair", OPERATOR, TECHNICIAN,
                MaintenanceSlaSeason.HIGH, 4, deadline.minusSeconds(4 * 3600L), deadline);
    }

    private static Vehicle vehicle(VehicleStatus status) {
        Vehicle vehicle = new Vehicle("ES-001", VehicleType.E_BIKE, "HUB-TEST");
        vehicle.setStatus(status);
        vehicle.setFault("brake sensor fault");
        return vehicle;
    }

    private static MaintenanceTicketRequest request() {
        return new MaintenanceTicketRequest("ES-001", TECHNICIAN, "Brake inspection");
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
