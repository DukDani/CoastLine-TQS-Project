package pt.ua.coastline.trip;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import pt.ua.coastline.TestcontainersConfiguration;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class TripRepositoryIT {

    private static final Instant NOW = Instant.parse("2026-12-05T10:00:00Z");

    @Autowired
    private TripRepository trips;

    @Test
    void anActiveTripIsFoundByTourist() {
        trips.saveAndFlush(new Trip("CB-001", "ana.viagem@example.com", NOW));

        assertThat(trips.existsByUserEmailAndEndedAtIsNull("ana.viagem@example.com")).isTrue();
        assertThat(trips.existsByUserEmailAndEndedAtIsNull("rui.viagem@example.com")).isFalse();
        assertThat(trips.findByVehicleCode("CB-001")).hasSize(1);
    }

    @Test
    void theDatabaseRefusesASecondActiveTripForTheSameTouristBR9() {
        trips.saveAndFlush(new Trip("CB-001", "ana.viagem@example.com", NOW));

        assertThatThrownBy(() -> trips.saveAndFlush(new Trip("EB-001", "ana.viagem@example.com", NOW)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void theDatabaseRefusesASecondActiveTripOnTheSameVehicle() {
        trips.saveAndFlush(new Trip("CB-001", "ana.viagem@example.com", NOW));

        assertThatThrownBy(() -> trips.saveAndFlush(new Trip("CB-001", "rui.viagem@example.com", NOW)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void tripHistoryIsScopedToTheTouristAndSortedByStartDescending() {
        Trip old = trips.saveAndFlush(new Trip("CB-001", "ana.viagem@example.com", NOW));
        old.finish(NOW.plusSeconds(1800));
        trips.flush();
        Trip recent = trips.saveAndFlush(new Trip("EB-001", "ana.viagem@example.com", NOW.plusSeconds(3600)));
        Trip otherTourist = trips.saveAndFlush(new Trip("ES-001", "rui.viagem@example.com", NOW.plusSeconds(3600)));

        assertThat(trips.findByUserEmailOrderByStartedAtDesc("ana.viagem@example.com"))
                .extracting(Trip::getVehicleCode)
                .containsExactly(recent.getVehicleCode(), old.getVehicleCode());
        assertThat(trips.findByUserEmailOrderByStartedAtDesc("rui.viagem@example.com"))
                .extracting(Trip::getVehicleCode)
                .containsExactly(otherTourist.getVehicleCode());
    }

    @Test
    void finishingATripPersistsItsEndTime() {
        Trip trip = trips.saveAndFlush(new Trip("CB-001", "ana.viagem@example.com", NOW));
        Instant endedAt = NOW.plusSeconds(3600);

        trip.finish(endedAt);
        trips.flush();

        assertThat(trips.findById(trip.getId())).hasValueSatisfying(
                found -> assertThat(found.getEndedAt()).isEqualTo(endedAt));
    }
}
