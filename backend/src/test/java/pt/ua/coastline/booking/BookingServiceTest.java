package pt.ua.coastline.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pt.ua.coastline.trip.ActiveTripException;
import pt.ua.coastline.trip.TripDto;
import pt.ua.coastline.trip.TripService;
import pt.ua.coastline.trip.VehicleNotAvailableException;
import pt.ua.coastline.vehicle.Vehicle;
import pt.ua.coastline.vehicle.VehicleNotFoundException;
import pt.ua.coastline.vehicle.VehicleRepository;
import pt.ua.coastline.vehicle.VehicleStatus;
import pt.ua.coastline.vehicle.VehicleType;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-05T10:00:00Z");
    private static final String ANA = "ana.viagem@example.com";
    private static final Instant START = NOW.plus(Duration.ofHours(1));
    private static final Instant END = NOW.plus(Duration.ofHours(2));

    @Mock
    private BookingRepository bookings;

    @Mock
    private VehicleRepository vehicles;

    @Mock
    private TripService trips;

    private BookingService service;

    @BeforeEach
    void setUp() {
        service = new BookingService(bookings, vehicles, trips, Clock.fixed(NOW, ZoneOffset.UTC), 15);
    }

    private Vehicle vehicle(VehicleStatus status, int battery) {
        Vehicle vehicle = new Vehicle("UB-001", VehicleType.E_BIKE, "HUB-CENTRO");
        vehicle.setStatus(status);
        vehicle.setBatteryLevel(battery);
        return vehicle;
    }

    private BookingRequest request(Instant from, Instant to) {
        return new BookingRequest("UB-001", from, to);
    }

    // ---- book

    @Test
    void bookingAnAvailableVehicleReservesIt() {
        Vehicle vehicle = vehicle(VehicleStatus.AVAILABLE, 80);
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle));
        when(bookings.existsOverlapping("UB-001", BookingStatus.BOOKED, START, END)).thenReturn(false);
        when(bookings.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BookingDto result = service.book(ANA, request(START, END));

        assertThat(result.status()).isEqualTo(BookingStatus.BOOKED);
        assertThat(result.startsAt()).isEqualTo(START);
        assertThat(result.endsAt()).isEqualTo(END);
        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.RESERVED);
        verify(vehicles).recordStatusChange("UB-001", "AVAILABLE", "RESERVED", "TRANSITION", NOW);
    }

    @Test
    void aVehicleThatIsAlreadyReservedCanTakeAnotherSlot() {
        Vehicle vehicle = vehicle(VehicleStatus.RESERVED, 80);
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle));
        when(bookings.existsOverlapping("UB-001", BookingStatus.BOOKED, START, END)).thenReturn(false);
        when(bookings.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.book(ANA, request(START, END));

        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.RESERVED);
        verify(vehicles, never()).recordStatusChange(any(), any(), any(), any(), any());
    }

    @Test
    void anOverlappingSlotIsRefusedBR10() {
        Vehicle vehicle = vehicle(VehicleStatus.RESERVED, 80);
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle));
        when(bookings.existsOverlapping("UB-001", BookingStatus.BOOKED, START, END)).thenReturn(true);

        assertThatThrownBy(() -> service.book(ANA, request(START, END))).isInstanceOf(BookingOverlapException.class);
        verify(bookings, never()).save(any(Booking.class));
    }

    @ParameterizedTest
    @CsvSource({"-60, 3600", "0, 3600", "3600, 3600", "3600, 1800"})
    void aBookingMustStartInTheFutureAndEndAfterItStarts(long startOffsetSeconds, long endOffsetSeconds) {
        BookingRequest invalid = request(NOW.plusSeconds(startOffsetSeconds), NOW.plusSeconds(endOffsetSeconds));

        assertThatThrownBy(() -> service.book(ANA, invalid)).isInstanceOf(InvalidBookingPeriodException.class);
        verifyNoInteractions(vehicles, bookings);
    }

    @Test
    void anUnknownVehicleIsNotFound() {
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.book(ANA, request(START, END))).isInstanceOf(VehicleNotFoundException.class);
    }

    @Test
    void aBatteryBelowTheMinimumCannotBeBookedBR2() {
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle(VehicleStatus.AVAILABLE, 14)));

        assertThatThrownBy(() -> service.book(ANA, request(START, END))).isInstanceOf(VehicleNotAvailableException.class);
        verify(bookings, never()).save(any(Booking.class));
    }

    @Test
    void aBatteryOfExactlyTheMinimumCanBeBookedBR2() {
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle(VehicleStatus.AVAILABLE, 15)));
        when(bookings.existsOverlapping("UB-001", BookingStatus.BOOKED, START, END)).thenReturn(false);
        when(bookings.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(service.book(ANA, request(START, END)).status()).isEqualTo(BookingStatus.BOOKED);
    }

    @ParameterizedTest
    @EnumSource(value = VehicleStatus.class, names = {"AVAILABLE", "RESERVED"}, mode = EnumSource.Mode.EXCLUDE)
    void aVehicleThatIsNotAvailableOrReservedCannotBeBooked(VehicleStatus status) {
        Vehicle vehicle = vehicle(status, 80);
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle));

        assertThatThrownBy(() -> service.book(ANA, request(START, END))).isInstanceOf(VehicleNotAvailableException.class);
        assertThat(vehicle.getStatus()).isEqualTo(status);
    }

    @Test
    void aVehicleWithAReportedFaultCannotBeBooked() {
        Vehicle vehicle = vehicle(VehicleStatus.AVAILABLE, 90);
        vehicle.setFault("BRAKE_FAILURE");
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle));

        assertThatThrownBy(() -> service.book(ANA, request(START, END)))
                .isInstanceOf(VehicleNotAvailableException.class);
        verify(bookings, never()).save(any(Booking.class));
    }

    @Test
    void aTouristGetsOnlyTheirOwnReservationsInNewestStartOrder() {
        Booking later = new Booking("UB-002", ANA, START.plusSeconds(3600), END.plusSeconds(3600));
        Booking earlier = new Booking("UB-001", ANA, START, END);
        when(bookings.findByUserEmailOrderByStartsAtDesc(ANA)).thenReturn(List.of(later, earlier));

        List<BookingDto> result = service.list(ANA);

        assertThat(result).extracting(BookingDto::vehicleCode).containsExactly("UB-002", "UB-001");
        verify(bookings).findByUserEmailOrderByStartsAtDesc(ANA);
    }

    // ---- unlock

    private Booking bookingStartingAt(Instant startsAt) {
        return new Booking("UB-001", ANA, startsAt, startsAt.plus(Duration.ofHours(1)));
    }

    @ParameterizedTest
    @CsvSource({"0", "-600", "-899"})
    void theBookerUnlocksFromTheStartTimeUntilItExpiresBR11(long startOffsetSeconds) {
        Booking booking = bookingStartingAt(NOW.plusSeconds(startOffsetSeconds));
        Vehicle vehicle = vehicle(VehicleStatus.RESERVED, 80);
        TripDto trip = new TripDto(1L, "UB-001", NOW);
        when(bookings.findByIdForUpdate(7L)).thenReturn(Optional.of(booking));
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle));
        when(trips.start(ANA, vehicle, booking.getEndsAt())).thenReturn(trip);

        assertThat(service.unlock(ANA, 7L)).isEqualTo(trip);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.UNLOCKED);
    }

    @ParameterizedTest
    @CsvSource({"1", "3600", "-900", "-1800"})
    void tooEarlyOrExpiredBookingsCannotBeUnlockedBR11(long startOffsetSeconds) {
        Booking booking = bookingStartingAt(NOW.plusSeconds(startOffsetSeconds));
        when(bookings.findByIdForUpdate(7L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> service.unlock(ANA, 7L)).isInstanceOf(BookingNotUnlockableException.class);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.BOOKED);
        verifyNoInteractions(trips);
    }

    @Test
    void aBookingThatWasAlreadyUnlockedCannotBeUnlockedAgain() {
        Booking booking = bookingStartingAt(NOW.minusSeconds(60));
        booking.markUnlocked();
        when(bookings.findByIdForUpdate(7L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> service.unlock(ANA, 7L)).isInstanceOf(BookingNotUnlockableException.class);
    }

    @Test
    void onlyTheBookerCanUnlock() {
        when(bookings.findByIdForUpdate(7L)).thenReturn(Optional.of(bookingStartingAt(NOW.minusSeconds(60))));

        assertThatThrownBy(() -> service.unlock("rui.viagem@example.com", 7L)).isInstanceOf(NotYourBookingException.class);
        verifyNoInteractions(trips);
    }

    @Test
    void anUnknownBookingIsNotFound() {
        when(bookings.findByIdForUpdate(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.unlock(ANA, 7L)).isInstanceOf(BookingNotFoundException.class);
    }

    @Test
    void aTouristWithAnActiveTripCannotUnlockABookingBR9() {
        Booking booking = bookingStartingAt(NOW.minusSeconds(60));
        Vehicle vehicle = vehicle(VehicleStatus.RESERVED, 80);
        when(bookings.findByIdForUpdate(7L)).thenReturn(Optional.of(booking));
        when(vehicles.findByCodeForUpdate("UB-001")).thenReturn(Optional.of(vehicle));
        when(trips.start(ANA, vehicle, booking.getEndsAt())).thenThrow(new ActiveTripException(ANA));

        assertThatThrownBy(() -> service.unlock(ANA, 7L)).isInstanceOf(ActiveTripException.class);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.BOOKED);
    }
}
