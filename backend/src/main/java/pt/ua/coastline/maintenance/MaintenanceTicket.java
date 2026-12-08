package pt.ua.coastline.maintenance;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "maintenance_ticket")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MaintenanceTicket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "vehicle_code", nullable = false, length = 32)
    private String vehicleCode;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(name = "opened_by", nullable = false, length = 254)
    private String openedBy;

    @Column(name = "technician_email", nullable = false, length = 254)
    private String technicianEmail;

    @Enumerated(EnumType.STRING)
    @Column(name = "sla_season", nullable = false, length = 16)
    private MaintenanceSlaSeason slaSeason;

    @Column(name = "sla_hours", nullable = false)
    private int slaHours;

    @Column(name = "opened_at", nullable = false)
    private Instant openedAt;

    @Column(name = "deadline_at", nullable = false)
    private Instant deadlineAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    @Column(name = "sla_breached", nullable = false)
    private boolean slaBreached;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private MaintenanceTicketStatus status;

    public MaintenanceTicket(
            String vehicleCode,
            String description,
            String openedBy,
            String technicianEmail,
            MaintenanceSlaSeason slaSeason,
            int slaHours,
            Instant openedAt,
            Instant deadlineAt) {
        this.vehicleCode = vehicleCode;
        this.description = description;
        this.openedBy = openedBy;
        this.technicianEmail = technicianEmail;
        this.slaSeason = slaSeason;
        this.slaHours = slaHours;
        this.openedAt = openedAt;
        this.deadlineAt = deadlineAt;
        this.status = MaintenanceTicketStatus.OPEN;
        this.slaBreached = false;
    }

    public void complete(Instant completedAt) {
        this.status = MaintenanceTicketStatus.CLOSED;
        this.closedAt = completedAt;
        this.slaBreached = completedAt.isAfter(deadlineAt);
    }
}
