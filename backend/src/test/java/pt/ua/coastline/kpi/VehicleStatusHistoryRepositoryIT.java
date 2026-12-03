package pt.ua.coastline.kpi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import pt.ua.coastline.TestcontainersConfiguration;
import pt.ua.coastline.vehicle.VehicleRepository;

/**
 * US8.1 against PostgreSQL: the V7 snapshot, the native insert every state change goes through, and the query the
 * KPI report reads. Codes start with "HI-" so other tests' rows in the shared database do not get in the way.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class VehicleStatusHistoryRepositoryIT {

    private static final Instant T0 = Instant.parse("2026-10-01T08:00:00Z");

    @Autowired
    private VehicleStatusHistoryRepository history;

    @Autowired
    private VehicleRepository vehicles;

    @Test
    void theMigrationTakesASnapshotOfEverySeededVehicle() {
        List<VehicleStatusHistory> snapshots = history
                .findByChangedAtLessThanOrderByVehicleCodeAscChangedAtAsc(Instant.parse("2100-01-01T00:00:00Z"))
                .stream()
                .filter(event -> event.getEventKind().equals("SNAPSHOT"))
                .toList();

        assertThat(snapshots).extracting(VehicleStatusHistory::getVehicleCode)
                .contains("EB-001", "EB-002", "CB-001");
        assertThat(snapshots).allSatisfy(snapshot -> {
            assertThat(snapshot.getFromStatus()).isNull();
            assertThat(snapshot.getToStatus()).isNotBlank();
        });
    }

    @Test
    void recordedChangesAreReadPerVehicleInTimeOrderAndBeforeTheEndOfThePeriod() {
        vehicles.recordStatusChange("HI-002", null, "AVAILABLE", "REGISTERED", T0);
        vehicles.recordStatusChange("HI-001", "IN_USE", "AVAILABLE", "TRANSITION", T0.plusSeconds(600));
        vehicles.recordStatusChange("HI-001", "AVAILABLE", "IN_USE", "TRANSITION", T0.plusSeconds(60));
        vehicles.recordStatusChange("HI-001", "AVAILABLE", "MAINTENANCE", "TRANSITION", T0.plusSeconds(7200));

        List<VehicleStatusHistory> events = history
                .findByChangedAtLessThanOrderByVehicleCodeAscChangedAtAsc(T0.plusSeconds(3600))
                .stream()
                .filter(event -> event.getVehicleCode().startsWith("HI-"))
                .toList();

        assertThat(events).extracting(VehicleStatusHistory::getVehicleCode, VehicleStatusHistory::getToStatus)
                .containsExactly(
                        tuple("HI-001", "IN_USE"),
                        tuple("HI-001", "AVAILABLE"),
                        tuple("HI-002", "AVAILABLE"));
        assertThat(events.get(0).getChangedAt()).isEqualTo(T0.plusSeconds(60));
        assertThat(events.get(2).getEventKind()).isEqualTo("REGISTERED");
        assertThat(events.get(2).getFromStatus()).isNull();
    }
}
