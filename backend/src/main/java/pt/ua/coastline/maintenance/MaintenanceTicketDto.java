package pt.ua.coastline.maintenance;

import java.time.Instant;

public record MaintenanceTicketDto(
        Long id,
        String vehicleCode,
        String description,
        String openedBy,
        String technicianEmail,
        MaintenanceSlaSeason slaSeason,
        int slaHours,
        Instant openedAt,
        Instant deadlineAt,
        MaintenanceTicketStatus status,
        Instant closedAt,
        boolean slaBreached) {

    public static MaintenanceTicketDto from(MaintenanceTicket ticket) {
        return new MaintenanceTicketDto(
                ticket.getId(),
                ticket.getVehicleCode(),
                ticket.getDescription(),
                ticket.getOpenedBy(),
                ticket.getTechnicianEmail(),
                ticket.getSlaSeason(),
                ticket.getSlaHours(),
                ticket.getOpenedAt(),
                ticket.getDeadlineAt(),
                ticket.getStatus(),
                ticket.getClosedAt(),
                ticket.isSlaBreached());
    }
}
