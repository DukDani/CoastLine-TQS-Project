package pt.ua.coastline.trip;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import pt.ua.coastline.vehicle.Vehicle;
import pt.ua.coastline.vehicle.VehicleNotFoundException;
import pt.ua.coastline.vehicle.VehicleRepository;
import pt.ua.coastline.vehicle.VehicleStatus;
import pt.ua.coastline.vehicle.VehicleType;

@ExtendWith(MockitoExtension.class)
class TripServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-05T10:00:00Z");
    private static final String TOURIST = "ana.viagem@example.com";

    @Mock
    private VehicleRepository vehicles;

    @Mock
    private TripRepository trips;

    private TripService service;

    @BeforeEach
    void setUp() {
        service = new TripService(vehicles, trips, Clock.fixed(NOW, ZoneOffset.UTC), 15);
    }

    private Vehicle vehicle(VehicleStatus status, int battery) {
        Vehicle vehicle = new Vehicle("UB-001", VehicleType.E_BIKE, "HUB-CENTRO");
        vehicle.setStatus(status);
        vehicle.setBatteryLevel(battery);
        return vehicle;
    }

    @Test
    void unlockingAnAvailableVehicleStartsATripAndUnlocksIt() {
        Vehicle vehicle = vehicle(VehicleStatus.AVAILABLE, 80);
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle));
        when(trips.existsByUserEmailAndEndedAtIsNull(TOURIST)).thenReturn(false);
        when(trips.saveAndFlush(any(Trip.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TripDto result = service.unlockNow(TOURIST, "UB-001");

        assertThat(result.vehicleCode()).isEqualTo("UB-001");
        assertThat(result.startedAt()).isEqualTo(NOW);
        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.IN_USE);
        assertThat(vehicle.isLocked()).isFalse();
        ArgumentCaptor<Trip> saved = forClass(Trip.class);
        verify(trips).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getUserEmail()).isEqualTo(TOURIST);
    }

    @Test
    void aBatteryOfExactlyTheMinimumCanBeUnlocked() {
        Vehicle vehicle = vehicle(VehicleStatus.AVAILABLE, 15);
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle));
        when(trips.saveAndFlush(any(Trip.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.unlockNow(TOURIST, "UB-001");

        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.IN_USE);
    }

    @Test
    void aBatteryBelowTheMinimumIsRefused() {
        Vehicle vehicle = vehicle(VehicleStatus.AVAILABLE, 14);
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle));

        assertThatThrownBy(() -> service.unlockNow(TOURIST, "UB-001")).isInstanceOf(VehicleNotAvailableException.class);
        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
        verify(trips, never()).saveAndFlush(any(Trip.class));
    }

    @ParameterizedTest
    @EnumSource(value = VehicleStatus.class, names = "AVAILABLE", mode = EnumSource.Mode.EXCLUDE)
    void onlyAnAvailableVehicleCanBeUnlockedNow(VehicleStatus status) {
        Vehicle vehicle = vehicle(status, 80);
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle));

        assertThatThrownBy(() -> service.unlockNow(TOURIST, "UB-001")).isInstanceOf(VehicleNotAvailableException.class);
        assertThat(vehicle.getStatus()).isEqualTo(status);
        verify(trips, never()).saveAndFlush(any(Trip.class));
    }

    @Test
    void anUnknownVehicleIsNotFound() {
        when(vehicles.findByCodeForUpdate("UB-404")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.unlockNow(TOURIST, "UB-404")).isInstanceOf(VehicleNotFoundException.class);
    }

    @Test
    void aTouristWithAnActiveTripCannotStartAnotherBR9() {
        Vehicle vehicle = vehicle(VehicleStatus.AVAILABLE, 80);
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle));
        when(trips.existsByUserEmailAndEndedAtIsNull(TOURIST)).thenReturn(true);

        assertThatThrownBy(() -> service.unlockNow(TOURIST, "UB-001")).isInstanceOf(ActiveTripException.class);
        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
        verify(trips, never()).saveAndFlush(any(Trip.class));
    }

    @Test
    void twoUnlocksAtTheSameTimeLoseToTheDatabaseIndexBR9() {
        Vehicle vehicle = vehicle(VehicleStatus.AVAILABLE, 80);
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle));
        when(trips.saveAndFlush(any(Trip.class))).thenThrow(new DataIntegrityViolationException("uq_trip_active_user"));

        assertThatThrownBy(() -> service.unlockNow(TOURIST, "UB-001")).isInstanceOf(ActiveTripException.class);
    }

    @Test
    void aReservedVehicleBelowTheMinimumBatteryCannotBeUnlockedThroughItsBookingBR2() {
        Vehicle vehicle = vehicle(VehicleStatus.RESERVED, 5);

        assertThatThrownBy(() -> service.start(TOURIST, vehicle)).isInstanceOf(VehicleNotAvailableException.class);
        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.RESERVED);
        assertThat(vehicle.isLocked()).isTrue();
        verify(trips, never()).saveAndFlush(any(Trip.class));
    }

    @Test
    void aReservedVehicleWithExactlyTheMinimumBatteryCanBeUnlockedThroughItsBooking() {
        Vehicle vehicle = vehicle(VehicleStatus.RESERVED, 15);
        when(trips.saveAndFlush(any(Trip.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.start(TOURIST, vehicle);

        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.IN_USE);
    }

    @Test
    void startingFromAReservedVehicleIsAllowedForTheBooker() {
        Vehicle vehicle = vehicle(VehicleStatus.RESERVED, 80);
        when(trips.saveAndFlush(any(Trip.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.start(TOURIST, vehicle);

        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.IN_USE);
        assertThat(vehicle.isLocked()).isFalse();
    }
}
