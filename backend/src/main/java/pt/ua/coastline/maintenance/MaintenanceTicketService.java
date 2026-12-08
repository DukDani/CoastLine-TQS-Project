package pt.ua.coastline.maintenance;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.coastline.identity.AppUser;
import pt.ua.coastline.identity.AppUserRepository;
import pt.ua.coastline.identity.Role;
import pt.ua.coastline.vehicle.Vehicle;
import pt.ua.coastline.vehicle.VehicleNotFoundException;
import pt.ua.coastline.vehicle.VehicleRepository;
import pt.ua.coastline.vehicle.VehicleStatus;

@Service
@RequiredArgsConstructor
public class MaintenanceTicketService {

    private final MaintenanceTicketRepository tickets;
    private final VehicleRepository vehicles;
    private final AppUserRepository users;
    private final MaintenanceSlaPolicy slaPolicy;
    private final MaintenanceClock clock;

    @Transactional(readOnly = true)
    public List<MaintenanceTicketDto> listTicketsForTechnician(String technicianEmail) {
        return tickets.findByTechnicianEmailOrderByDeadlineAtAscIdAsc(AppUser.normalizeEmail(technicianEmail))
                .stream().map(MaintenanceTicketDto::from).toList();
    }

    @Transactional(readOnly = true)
    public List<MaintenanceTechnicianDto> listTechnicians() {
        return users.findByRoleOrderByEmailAsc(Role.TECHNICIAN).stream()
                .map(MaintenanceTechnicianDto::from)
                .toList();
    }

    @Transactional
    public MaintenanceTicketDto openTicket(String operatorEmail, MaintenanceTicketRequest request) {
        String vehicleCode = request.vehicleCode().trim().toUpperCase(Locale.ROOT);
        Vehicle vehicle = vehicles.findByCodeForUpdate(vehicleCode)
                .orElseThrow(() -> new VehicleNotFoundException(vehicleCode));
        String technicianEmail = AppUser.normalizeEmail(request.technicianEmail());
        AppUser technician = users.findByEmail(technicianEmail)
                .filter(user -> user.getRole() == Role.TECHNICIAN)
                .orElseThrow(() -> new MaintenanceTechnicianNotFoundException(technicianEmail));

        VehicleStatus previousStatus = vehicle.getStatus();
        if (previousStatus != VehicleStatus.AVAILABLE && previousStatus != VehicleStatus.MAINTENANCE) {
            throw new InvalidMaintenanceVehicleStateException(vehicleCode, previousStatus);
        }

        Instant openedAt = clock.instant();
        MaintenanceSlaSeason season = slaPolicy.seasonAt(openedAt);
        int slaHours = slaPolicy.hoursFor(season);
        MaintenanceTicket ticket = tickets.save(new MaintenanceTicket(
                vehicleCode,
                request.description().trim(),
                AppUser.normalizeEmail(operatorEmail),
                technician.getEmail(),
                season,
                slaHours,
                openedAt,
                openedAt.plus(Duration.ofHours(slaHours))));

        if (previousStatus == VehicleStatus.AVAILABLE) {
            vehicle.setStatus(VehicleStatus.MAINTENANCE);
            vehicle.setLocked(true);
            vehicles.recordStatusChange(vehicleCode, previousStatus.name(), VehicleStatus.MAINTENANCE.name(),
                    "TRANSITION", openedAt);
        }
        return MaintenanceTicketDto.from(ticket);
    }

    @Transactional
    public MaintenanceTicketDto completeTicket(long ticketId, String technicianEmail) {
        MaintenanceTicket ticket = tickets.findByIdForUpdate(ticketId)
                .orElseThrow(() -> new MaintenanceTicketNotFoundException(ticketId));
        if (!ticket.getTechnicianEmail().equals(AppUser.normalizeEmail(technicianEmail))) {
            throw new MaintenanceTicketNotAssignedException(ticketId);
        }
        if (ticket.getStatus() != MaintenanceTicketStatus.OPEN) {
            throw new MaintenanceTicketAlreadyClosedException(ticketId);
        }

        Vehicle vehicle = vehicles.findByCodeForUpdate(ticket.getVehicleCode())
                .orElseThrow(() -> new VehicleNotFoundException(ticket.getVehicleCode()));
        Instant completedAt = clock.instant();
        ticket.complete(completedAt);
        // Flush the ticket closure before checking whether another open repair still blocks the vehicle.
        tickets.flush();
        if (vehicle.getStatus() == VehicleStatus.MAINTENANCE
                && !tickets.existsByVehicleCodeAndStatus(ticket.getVehicleCode(), MaintenanceTicketStatus.OPEN)) {
            vehicle.setStatus(VehicleStatus.AVAILABLE);
            vehicle.setFault(null);
            vehicle.setLocked(true);
            vehicles.recordStatusChange(ticket.getVehicleCode(), VehicleStatus.MAINTENANCE.name(),
                    VehicleStatus.AVAILABLE.name(), "TRANSITION", completedAt);
        }
        return MaintenanceTicketDto.from(ticket);
    }

}
