package pt.ua.coastline.booking;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import pt.ua.coastline.TestcontainersConfiguration;
import pt.ua.coastline.vehicle.VehicleRepository;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class BookingRepositoryIT {

    private static final Instant TEN = Instant.parse("2026-12-05T10:00:00Z");
    private static final Instant ELEVEN = Instant.parse("2026-12-05T11:00:00Z");

    @Autowired
    private BookingRepository bookings;

    @Autowired
    private VehicleRepository vehicles;

    private Booking saveBooking(String code, Instant from, Instant to) {
        return bookings.saveAndFlush(new Booking(code, "ana.viagem@example.com", from, to));
    }

    @Test
    void theMigrationMatchesTheEntityAndABookingStartsBooked() {
        Booking saved = saveBooking("CB-001", TEN, ELEVEN);

        assertThat(bookings.findById(saved.getId())).hasValueSatisfying(
                found -> assertThat(found.getStatus()).isEqualTo(BookingStatus.BOOKED));
    }

    @Test
    void overlapIsDetectedButBackToBackSlotsAreAllowedBR10() {
        saveBooking("CB-001", TEN, ELEVEN);

        // overlapping: end inside, start inside, covering, identical
        assertThat(bookings.existsOverlapping("CB-001", BookingStatus.BOOKED, TEN.minusSeconds(1800), TEN.plusSeconds(1800))).isTrue();
        assertThat(bookings.existsOverlapping("CB-001", BookingStatus.BOOKED, TEN.plusSeconds(1800), ELEVEN.plusSeconds(1800))).isTrue();
        assertThat(bookings.existsOverlapping("CB-001", BookingStatus.BOOKED, TEN.minusSeconds(60), ELEVEN.plusSeconds(60))).isTrue();
        assertThat(bookings.existsOverlapping("CB-001", BookingStatus.BOOKED, TEN, ELEVEN)).isTrue();
        // back-to-back: end = next start
        assertThat(bookings.existsOverlapping("CB-001", BookingStatus.BOOKED, ELEVEN, ELEVEN.plusSeconds(3600))).isFalse();
        assertThat(bookings.existsOverlapping("CB-001", BookingStatus.BOOKED, TEN.minusSeconds(3600), TEN)).isFalse();
    }

    @Test
    void otherVehiclesAndFinishedBookingsDoNotBlockASlot() {
        Booking expired = saveBooking("CB-001", TEN, ELEVEN);
        expired.markExpired();
        saveBooking("EB-001", TEN, ELEVEN);
        bookings.flush();

        assertThat(bookings.existsOverlapping("CB-001", BookingStatus.BOOKED, TEN, ELEVEN)).isFalse();
        assertThat(bookings.existsByVehicleCodeAndStatus("CB-001", BookingStatus.BOOKED)).isFalse();
        assertThat(bookings.existsByVehicleCodeAndStatus("EB-001", BookingStatus.BOOKED)).isTrue();
    }

    @Test
    void dueBookingsAreTheBookedOnesStartedAtOrBeforeTheLimitBR11() {
        saveBooking("CB-001", TEN.minusSeconds(900), ELEVEN);
        saveBooking("EB-001", TEN.minusSeconds(899), ELEVEN);
        Booking unlocked = saveBooking("EB-002", TEN.minusSeconds(3600), ELEVEN);
        unlocked.markUnlocked();
        bookings.flush();

        List<Booking> due = bookings.findDueForUpdate(BookingStatus.BOOKED, TEN.minusSeconds(900));

        assertThat(due).extracting(Booking::getVehicleCode).containsExactly("CB-001");
    }

    @Test
    void aBookingAndAVehicleCanBeLockedForUpdate() {
        Booking saved = saveBooking("CB-001", TEN, ELEVEN);

        assertThat(bookings.findByIdForUpdate(saved.getId())).isPresent();
        assertThat(vehicles.findByCodeForUpdate("CB-001")).isPresent();
        assertThat(vehicles.findByCodeForUpdate("XX-999")).isEmpty();
    }

    @Test
    void reservationHistoryIsScopedToTheTouristAndSortedByStartDescending() {
        Booking old = new Booking("CB-001", "ana.viagem@example.com", TEN, ELEVEN);
        Booking recent = new Booking("EB-001", "ana.viagem@example.com", ELEVEN, ELEVEN.plusSeconds(3600));
        Booking otherTourist = new Booking("ES-001", "rui.viagem@example.com", ELEVEN, ELEVEN.plusSeconds(3600));
        bookings.saveAllAndFlush(List.of(old, recent, otherTourist));

        assertThat(bookings.findByUserEmailOrderByStartsAtDesc("ana.viagem@example.com"))
                .extracting(Booking::getVehicleCode)
                .containsExactly("EB-001", "CB-001");
    }
}
