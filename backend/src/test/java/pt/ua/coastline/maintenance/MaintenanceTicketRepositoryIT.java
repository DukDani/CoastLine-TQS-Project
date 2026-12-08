package pt.ua.coastline.maintenance;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import pt.ua.coastline.TestcontainersConfiguration;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class MaintenanceTicketRepositoryIT {

    @Autowired private MaintenanceTicketRepository repository;

    @Test
    void persistsSlaAndOpenStatus() {
        Instant openedAt = Instant.parse("2026-07-01T10:00:00Z");
        MaintenanceTicket dueTomorrow = repository.saveAndFlush(new MaintenanceTicket(
                "CL51-IT-1", "Inspection", "operator@example.com", "tech@example.com",
                MaintenanceSlaSeason.OTHER, 24, openedAt, openedAt.plusSeconds(24 * 3600L)));
        repository.saveAndFlush(new MaintenanceTicket(
                "CL51-IT-2", "Brake repair", "operator@example.com", "tech@example.com",
                MaintenanceSlaSeason.HIGH, 4, openedAt, openedAt.plusSeconds(4 * 3600L)));

        assertThat(repository.findByVehicleCode("CL51-IT-1"))
                .singleElement()
                .satisfies(ticket -> {
                    assertThat(ticket.getSlaSeason()).isEqualTo(MaintenanceSlaSeason.OTHER);
                    assertThat(ticket.getSlaHours()).isEqualTo(24);
                    assertThat(ticket.getStatus()).isEqualTo(MaintenanceTicketStatus.OPEN);
                });
    }

    @Test
    void listsOnlyTechniciansTicketsInDeadlineOrderAndPersistsClosureDetails() {
        Instant openedAt = Instant.parse("2026-07-01T10:00:00Z");
        MaintenanceTicket later = repository.saveAndFlush(new MaintenanceTicket(
                "CL52-IT-LATE", "Later repair", "operator@example.com", "tech@example.com",
                MaintenanceSlaSeason.HIGH, 4, openedAt, openedAt.plusSeconds(4 * 3600L)));
        MaintenanceTicket sooner = repository.saveAndFlush(new MaintenanceTicket(
                "CL52-IT-SOON", "Sooner repair", "operator@example.com", "tech@example.com",
                MaintenanceSlaSeason.HIGH, 4, openedAt, openedAt.plusSeconds(2 * 3600L)));
        repository.saveAndFlush(new MaintenanceTicket(
                "CL52-IT-OTHER", "Other technician", "operator@example.com", "other@example.com",
                MaintenanceSlaSeason.HIGH, 4, openedAt, openedAt.plusSeconds(60)));

        assertThat(repository.findByTechnicianEmailOrderByDeadlineAtAscIdAsc("tech@example.com"))
                .extracting(MaintenanceTicket::getId).containsExactly(sooner.getId(), later.getId());

        Instant closedAt = later.getDeadlineAt().plusSeconds(1);
        later.complete(closedAt);
        repository.flush();
        MaintenanceTicket loaded = repository.findById(later.getId()).orElseThrow();
        assertThat(loaded.getStatus()).isEqualTo(MaintenanceTicketStatus.CLOSED);
        assertThat(loaded.getClosedAt()).isEqualTo(closedAt);
        assertThat(loaded.isSlaBreached()).isTrue();
    }
}
