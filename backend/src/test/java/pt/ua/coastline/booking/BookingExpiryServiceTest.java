package pt.ua.coastline.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pt.ua.coastline.vehicle.Vehicle;
import pt.ua.coastline.vehicle.VehicleRepository;
import pt.ua.coastline.vehicle.VehicleStatus;
import pt.ua.coastline.vehicle.VehicleType;

@ExtendWith(MockitoExtension.class)
class BookingExpiryServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-05T10:00:00Z");
    /** BR11: bookings that started at or before this moment are expired. */
    private static final Instant LIMIT = NOW.minus(Duration.ofMinutes(15));

    @Mock
    private BookingRepository bookings;

    @Mock
    private VehicleRepository vehicles;

    private BookingExpiryService service;

    @BeforeEach
    void setUp() {
        service = new BookingExpiryService(bookings, vehicles, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private Booking overdueBooking() {
        Instant start = NOW.minus(Duration.ofMinutes(16));
        return new Booking("UB-001", "ana.viagem@example.com", start, start.plus(Duration.ofHours(1)));
    }

    private Vehicle vehicle(VehicleStatus status) {
        Vehicle vehicle = new Vehicle("UB-001", VehicleType.E_BIKE, "HUB-CENTRO");
        vehicle.setStatus(status);
        return vehicle;
    }

    @Test
    void anOverdueBookingExpiresAndFreesTheVehicle() {
        Booking booking = overdueBooking();
        Vehicle vehicle = vehicle(VehicleStatus.RESERVED);
        when(bookings.findDueForUpdate(BookingStatus.BOOKED, LIMIT)).thenReturn(List.of(booking));
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle));
        when(bookings.existsByVehicleCodeAndStatus("UB-001", BookingStatus.BOOKED)).thenReturn(false);

        assertThat(service.expireOverdue()).isEqualTo(1);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.EXPIRED);
        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
        verify(vehicles).recordStatusChange("UB-001", "RESERVED", "AVAILABLE", "TRANSITION", NOW);
    }

    @Test
    void theVehicleStaysReservedWhileAnotherBookingHoldsIt() {
        Booking booking = overdueBooking();
        Vehicle vehicle = vehicle(VehicleStatus.RESERVED);
        when(bookings.findDueForUpdate(BookingStatus.BOOKED, LIMIT)).thenReturn(List.of(booking));
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle));
        when(bookings.existsByVehicleCodeAndStatus("UB-001", BookingStatus.BOOKED)).thenReturn(true);

        service.expireOverdue();

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.EXPIRED);
        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.RESERVED);
        verify(vehicles, never()).recordStatusChange(any(), any(), any(), any(), any());
    }

    @Test
    void aVehicleThatIsNotReservedIsLeftAlone() {
        Booking booking = overdueBooking();
        Vehicle vehicle = vehicle(VehicleStatus.MAINTENANCE);
        when(bookings.findDueForUpdate(BookingStatus.BOOKED, LIMIT)).thenReturn(List.of(booking));
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle));

        service.expireOverdue();

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.EXPIRED);
        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.MAINTENANCE);
    }

    @Test
    void nothingDueChangesNothing() {
        when(bookings.findDueForUpdate(BookingStatus.BOOKED, LIMIT)).thenReturn(List.of());

        assertThat(service.expireOverdue()).isZero();
        verifyNoInteractions(vehicles);
    }
}
