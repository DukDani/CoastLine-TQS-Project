package pt.ua.coastline.trip;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import pt.ua.coastline.hub.HubFullException;
import pt.ua.coastline.hub.HubParkingService;
import pt.ua.coastline.hub.HubSuggestion;
import pt.ua.coastline.hub.OutsideHubException;
import pt.ua.coastline.pass.NoValidPassException;
import pt.ua.coastline.pass.Pass;
import pt.ua.coastline.pass.PassWallet;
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

    @Mock
    private HubParkingService parking;

    @Mock
    private PassWallet wallet;

    @Mock
    private OvertimeBilling overtime;

    private final Pass dayPass = mock(Pass.class);

    private TripService service;

    @BeforeEach
    void setUp() {
        service = new TripService(vehicles, trips, parking, wallet, overtime, Clock.fixed(NOW, ZoneOffset.UTC), 15);
        lenient().when(overtime.currentMaxMinutes()).thenReturn(120);
        // most tests are about the vehicle, so the tourist holds a pass that covers the unlock (US2.1)
        lenient().when(dayPass.getId()).thenReturn(7L);
        lenient().when(wallet.useForUnlock(TOURIST, NOW)).thenReturn(dayPass);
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
        verify(vehicles).recordStatusChange("UB-001", "AVAILABLE", "IN_USE", "TRANSITION", NOW);
    }

    @Test
    void aTripStartedFromABookingKeepsTheBookingsEndBR5() {
        Vehicle vehicle = vehicle(VehicleStatus.RESERVED, 80);
        when(trips.saveAndFlush(any(Trip.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.start(TOURIST, vehicle, NOW.plusSeconds(1800));

        ArgumentCaptor<Trip> saved = forClass(Trip.class);
        verify(trips).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getBookedUntil()).isEqualTo(NOW.plusSeconds(1800));
    }

    @Test
    void theTripRecordsThePassThatPaidForTheUnlock() {
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle(VehicleStatus.AVAILABLE, 80)));
        when(trips.saveAndFlush(any(Trip.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.unlockNow(TOURIST, "UB-001");

        ArgumentCaptor<Trip> saved = forClass(Trip.class);
        verify(trips).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getPassId()).isEqualTo(7L);
    }

    @Test
    void withoutAValidPassTheUnlockIsRefusedAndNothingChanges() {
        Vehicle vehicle = vehicle(VehicleStatus.AVAILABLE, 80);
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle));
        when(wallet.useForUnlock(TOURIST, NOW)).thenThrow(new NoValidPassException(TOURIST));

        assertThatThrownBy(() -> service.unlockNow(TOURIST, "UB-001")).isInstanceOf(NoValidPassException.class);
        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
        assertThat(vehicle.isLocked()).isTrue();
        verify(trips, never()).saveAndFlush(any(Trip.class));
        verify(vehicles, never()).recordStatusChange(any(), any(), any(), any(), any());
    }

    @Test
    void aVehicleThatCannotBeUnlockedNeverTouchesThePass() {
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle(VehicleStatus.AVAILABLE, 14)));

        assertThatThrownBy(() -> service.unlockNow(TOURIST, "UB-001")).isInstanceOf(VehicleNotAvailableException.class);
        verify(wallet, never()).useForUnlock(any(), any());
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
        verify(vehicles).recordStatusChange("UB-001", "RESERVED", "IN_USE", "TRANSITION", NOW);
    }

    @Test
    void aReportedFaultPreventsStartingAReservedVehicle() {
        Vehicle vehicle = vehicle(VehicleStatus.RESERVED, 90);
        vehicle.setFault("BRAKE_FAILURE");

        assertThatThrownBy(() -> service.start(TOURIST, vehicle)).isInstanceOf(VehicleNotAvailableException.class);
        verify(trips, never()).saveAndFlush(any(Trip.class));
    }

    @Test
    void listingTripsReturnsOnlyTheTouristsTrips() {
        Trip trip = new Trip("UB-001", TOURIST, NOW.minusSeconds(60));
        when(trips.findByUserEmailOrderByStartedAtDesc(TOURIST)).thenReturn(List.of(trip));

        List<TripDto> result = service.list(TOURIST);

        assertThat(result).extracting(TripDto::vehicleCode).containsExactly("UB-001");
        assertThat(result.getFirst().endedAt()).isNull();
    }

    @Test
    void finishingAHealthyTripReturnsAndLocksTheVehicle() {
        Trip trip = new Trip("UB-001", TOURIST, NOW.minusSeconds(600));
        Vehicle vehicle = vehicle(VehicleStatus.IN_USE, 80);
        when(trips.findByIdForUpdate(7L)).thenReturn(Optional.of(trip));
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle));

        TripDto result = service.finish(TOURIST, 7L);

        assertThat(result.startedAt()).isEqualTo(NOW.minusSeconds(600));
        assertThat(result.endedAt()).isEqualTo(NOW);
        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
        assertThat(vehicle.isLocked()).isTrue();
        verify(parking).park(vehicle);
        assertThat(trip.getMaxTripMinutes()).isEqualTo(120);
        verify(vehicles).recordStatusChange("UB-001", "IN_USE", "AVAILABLE", "TRANSITION", NOW);
        verify(overtime).chargeFor(trip);
    }

    @Test
    void aTripOutsideAnyHubStaysActiveBR4() {
        Trip trip = new Trip("UB-001", TOURIST, NOW.minusSeconds(600));
        Vehicle vehicle = vehicle(VehicleStatus.IN_USE, 80);
        vehicle.setLocked(false);
        when(trips.findByIdForUpdate(7L)).thenReturn(Optional.of(trip));
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle));
        doThrow(new OutsideHubException("UB-001", false)).when(parking).park(vehicle);

        assertThatThrownBy(() -> service.finish(TOURIST, 7L)).isInstanceOf(OutsideHubException.class);
        verify(overtime, never()).chargeFor(any());

        assertThat(trip.getEndedAt()).isNull();
        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.IN_USE);
        assertThat(vehicle.isLocked()).isFalse();
        verify(vehicles, never()).recordStatusChange(any(), any(), any(), any(), any());
    }

    @Test
    void aTripAtAFullHubStaysActiveBR3() {
        Trip trip = new Trip("UB-001", TOURIST, NOW.minusSeconds(600));
        Vehicle vehicle = vehicle(VehicleStatus.IN_USE, 80);
        vehicle.setLocked(false);
        when(trips.findByIdForUpdate(7L)).thenReturn(Optional.of(trip));
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle));
        doThrow(new HubFullException("HUB-CENTRO", new HubSuggestion("HUB-PRAIA", "Praia", 500)))
                .when(parking).park(vehicle);

        assertThatThrownBy(() -> service.finish(TOURIST, 7L)).isInstanceOf(HubFullException.class);

        assertThat(trip.getEndedAt()).isNull();
        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.IN_USE);
        assertThat(vehicle.isLocked()).isFalse();
    }

    @Test
    void finishingBelowTheBatteryThresholdSendsTheVehicleToMaintenance() {
        Trip trip = new Trip("UB-001", TOURIST, NOW.minusSeconds(600));
        Vehicle vehicle = vehicle(VehicleStatus.IN_USE, 14);
        when(trips.findByIdForUpdate(7L)).thenReturn(Optional.of(trip));
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle));

        service.finish(TOURIST, 7L);

        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.MAINTENANCE);
        assertThat(vehicle.isLocked()).isTrue();
        verify(vehicles).recordStatusChange("UB-001", "IN_USE", "MAINTENANCE", "TRANSITION", NOW);
    }

    @Test
    void finishingAfterAFaultWasReportedSendsTheVehicleToMaintenance() {
        Trip trip = new Trip("UB-001", TOURIST, NOW.minusSeconds(600));
        Vehicle vehicle = vehicle(VehicleStatus.IN_USE, 80);
        vehicle.setFault("BRAKE_FAILURE");
        when(trips.findByIdForUpdate(7L)).thenReturn(Optional.of(trip));
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle));

        service.finish(TOURIST, 7L);

        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.MAINTENANCE);
        assertThat(vehicle.isLocked()).isTrue();
    }

    @Test
    void onlyTheTouristWhoStartedTheTripCanFinishIt() {
        Trip trip = new Trip("UB-001", TOURIST, NOW.minusSeconds(600));
        when(trips.findByIdForUpdate(7L)).thenReturn(Optional.of(trip));

        assertThatThrownBy(() -> service.finish("rui.viagem@example.com", 7L))
                .isInstanceOf(NotYourTripException.class);
        verify(vehicles, never()).findByCodeForUpdate(any());
    }

    @Test
    void anAlreadyEndedTripCannotBeFinishedAgain() {
        Trip trip = new Trip("UB-001", TOURIST, NOW.minusSeconds(600));
        trip.finish(NOW.minusSeconds(30));
        when(trips.findByIdForUpdate(7L)).thenReturn(Optional.of(trip));

        assertThatThrownBy(() -> service.finish(TOURIST, 7L)).isInstanceOf(TripAlreadyEndedException.class);
        verify(vehicles, never()).findByCodeForUpdate(any());
    }

    @Test
    void aTouristGetsTheirOwnTrip() {
        when(trips.findById(7L)).thenReturn(Optional.of(new Trip("UB-001", TOURIST, NOW.minusSeconds(600))));

        assertThat(service.get(TOURIST, 7L).vehicleCode()).isEqualTo("UB-001");
    }

    @Test
    void anotherTouristsTripIsRefused() {
        when(trips.findById(7L)).thenReturn(Optional.of(new Trip("UB-001", "rui@example.com", NOW.minusSeconds(600))));

        assertThatThrownBy(() -> service.get(TOURIST, 7L)).isInstanceOf(NotYourTripException.class);
    }

    @Test
    void anUnknownTripCannotBeRead() {
        when(trips.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(TOURIST, 7L)).isInstanceOf(TripNotFoundException.class);
    }

    @Test
    void anUnknownTripIsNotFound() {
        when(trips.findByIdForUpdate(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.finish(TOURIST, 7L)).isInstanceOf(TripNotFoundException.class);
    }

    @Test
    void anAlreadyMaintainedVehicleRemainsInMaintenanceWhenTheTripEnds() {
        Trip trip = new Trip("UB-001", TOURIST, NOW.minusSeconds(600));
        Vehicle vehicle = vehicle(VehicleStatus.MAINTENANCE, 80);
        when(trips.findByIdForUpdate(7L)).thenReturn(Optional.of(trip));
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle));

        service.finish(TOURIST, 7L);

        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.MAINTENANCE);
        assertThat(vehicle.isLocked()).isTrue();
        verify(vehicles, never()).recordStatusChange(any(), any(), any(), any(), any());
    }
}
