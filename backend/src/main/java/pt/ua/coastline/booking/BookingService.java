package pt.ua.coastline.booking;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.coastline.trip.TripDto;
import pt.ua.coastline.trip.TripService;
import pt.ua.coastline.trip.VehicleNotAvailableException;
import pt.ua.coastline.vehicle.Vehicle;
import pt.ua.coastline.vehicle.VehicleNotFoundException;
import pt.ua.coastline.vehicle.VehicleRepository;
import pt.ua.coastline.vehicle.VehicleStatus;

/** US3.2: book a vehicle for later (BR10) and unlock the booking (BR9, BR11). */
@Service
public class BookingService {

    private final BookingRepository bookings;
    private final VehicleRepository vehicles;
    private final TripService trips;
    private final Clock clock;
    private final int minBattery;

    public BookingService(
            BookingRepository bookings,
            VehicleRepository vehicles,
            TripService trips,
            Clock clock,
            @Value("${coastline.telemetry.low-battery-threshold:15}") int minBattery) {
        this.bookings = bookings;
        this.vehicles = vehicles;
        this.trips = trips;
        this.clock = clock;
        this.minBattery = minBattery;
    }

    @Transactional
    public BookingDto book(String userEmail, BookingRequest request) {
        if (!request.startsAt().isAfter(clock.instant()) || !request.endsAt().isAfter(request.startsAt())) {
            throw new InvalidBookingPeriodException();
        }
        // The row lock serialises bookings of one vehicle: when two requests race for the same slot, the second
        // waits for the first to commit and then sees its booking, so exactly one succeeds (BR10).
        Vehicle vehicle = vehicles.findByCodeForUpdate(request.vehicleCode())
                .orElseThrow(() -> new VehicleNotFoundException(request.vehicleCode()));
        boolean bookable = vehicle.getStatus() == VehicleStatus.AVAILABLE || vehicle.getStatus() == VehicleStatus.RESERVED;
        if (!bookable || vehicle.getBatteryLevel() < minBattery
                || (vehicle.getFault() != null && !vehicle.getFault().isBlank())) {
            throw new VehicleNotAvailableException(vehicle.getCode());
        }
        if (bookings.existsOverlapping(vehicle.getCode(), BookingStatus.BOOKED, request.startsAt(), request.endsAt())) {
            throw new BookingOverlapException(vehicle.getCode());
        }
        Booking booking = bookings.save(
                new Booking(vehicle.getCode(), userEmail, request.startsAt(), request.endsAt()));
        if (vehicle.getStatus() == VehicleStatus.AVAILABLE) {
            vehicle.setStatus(VehicleStatus.RESERVED);
            // US8.1: a reserved vehicle is not available, so the KPI history needs this change too
            vehicles.recordStatusChange(vehicle.getCode(), VehicleStatus.AVAILABLE.name(),
                    VehicleStatus.RESERVED.name(), "TRANSITION", clock.instant());
        }
        return BookingDto.from(booking);
    }

    @Transactional(readOnly = true)
    public List<BookingDto> list(String userEmail) {
        return bookings.findByUserEmailOrderByStartsAtDesc(userEmail).stream()
                .map(BookingDto::from)
                .toList();
    }

    /** The booker unlocks the reserved vehicle from the start time until the booking expires (BR11). */
    @Transactional
    public TripDto unlock(String userEmail, Long bookingId) {
        // Locks are taken booking first, then vehicle, in the same order as the expiry job.
        Booking booking = bookings.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new BookingNotFoundException(bookingId));
        if (!booking.getUserEmail().equals(userEmail)) {
            throw new NotYourBookingException(bookingId);
        }
        Instant now = clock.instant();
        if (!booking.isUnlockableAt(now)) {
            throw new BookingNotUnlockableException(bookingId);
        }
        Vehicle vehicle = vehicles.findByCodeForUpdate(booking.getVehicleCode())
                .orElseThrow(() -> new VehicleNotFoundException(booking.getVehicleCode()));
        // BR5: a booked trip may run until the booking ends
        TripDto trip = trips.start(userEmail, vehicle, booking.getEndsAt());
        booking.markUnlocked();
        return trip;
    }
}
