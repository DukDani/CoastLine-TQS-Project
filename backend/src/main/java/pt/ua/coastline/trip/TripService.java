package pt.ua.coastline.trip;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.coastline.hub.HubParkingService;
import pt.ua.coastline.pass.Pass;
import pt.ua.coastline.pass.PassWallet;
import pt.ua.coastline.vehicle.Vehicle;
import pt.ua.coastline.vehicle.VehicleNotFoundException;
import pt.ua.coastline.vehicle.VehicleRepository;
import pt.ua.coastline.vehicle.VehicleStatus;

/**
 * US3.2: unlocking a vehicle starts a trip. BR9: one active trip per tourist; BR2: minimum battery; US2.1: the unlock
 * is paid by a pass or a single trip.
 */
@Service
public class TripService {

    private final VehicleRepository vehicles;
    private final TripRepository trips;
    private final HubParkingService parking;
    private final PassWallet wallet;
    private final OvertimeBilling overtime;
    private final Clock clock;
    private final int minBattery;

    public TripService(
            VehicleRepository vehicles,
            TripRepository trips,
            HubParkingService parking,
            PassWallet wallet,
            OvertimeBilling overtime,
            Clock clock,
            @Value("${coastline.telemetry.low-battery-threshold:15}") int minBattery) {
        this.vehicles = vehicles;
        this.trips = trips;
        this.parking = parking;
        this.wallet = wallet;
        this.overtime = overtime;
        this.clock = clock;
        this.minBattery = minBattery;
    }

    /** Unlock now: the vehicle must be AVAILABLE (a reserved one is kept for the person who booked it). */
    @Transactional
    public TripDto unlockNow(String userEmail, String vehicleCode) {
        // the row lock makes two tourists racing for the same vehicle take turns: the second sees IN_USE
        Vehicle vehicle = vehicles.findByCodeForUpdate(vehicleCode)
                .orElseThrow(() -> new VehicleNotFoundException(vehicleCode));
        if (vehicle.getStatus() != VehicleStatus.AVAILABLE) {
            throw new VehicleNotAvailableException(vehicleCode);
        }
        return start(userEmail, vehicle);
    }

    /**
     * Starts the trip for a vehicle that the caller has locked. Both ways in (unlock now, unlock a booking) end
     * here, so the rules every trip needs are checked once: BR9, a BR13 transition (available or reserved to in
     * use), BR2 and a valid pass (US2.1, BR6). Telemetry only moves an AVAILABLE vehicle to maintenance, so a reserved one can have fallen
     * below the minimum battery since it was booked.
     */
    @Transactional
    public TripDto start(String userEmail, Vehicle vehicle) {
        return start(userEmail, vehicle, null);
    }

    /** As {@link #start(String, Vehicle)} for a booked vehicle: the trip may run until the booking ends (BR5). */
    @Transactional
    public TripDto start(String userEmail, Vehicle vehicle, Instant bookedUntil) {
        if (trips.existsByUserEmailAndEndedAtIsNull(userEmail)) {
            throw new ActiveTripException(userEmail);
        }
        if (!vehicle.getStatus().canTransitionTo(VehicleStatus.IN_USE)) {
            throw new VehicleNotAvailableException(vehicle.getCode());
        }
        if (vehicle.getBatteryLevel() < minBattery
                || (vehicle.getFault() != null && !vehicle.getFault().isBlank())) {
            throw new VehicleNotAvailableException(vehicle.getCode());
        }
        // checked last, so a refused unlock never starts a pass; the transaction undoes it if the save below fails
        Pass pass = wallet.useForUnlock(userEmail, clock.instant());
        VehicleStatus previous = vehicle.getStatus();
        vehicle.setStatus(VehicleStatus.IN_USE);
        vehicle.setLocked(false);
        // US8.1: utilization is the time spent IN_USE, so the start of every trip goes into the history
        vehicles.recordStatusChange(vehicle.getCode(), previous.name(), VehicleStatus.IN_USE.name(), "TRANSITION",
                clock.instant());
        try {
            // flush here so the database's unique active-trip indexes are checked inside this try
            return TripDto.from(trips.saveAndFlush(new Trip(vehicle.getCode(), userEmail, clock.instant(), pass.getId(), bookedUntil)));
        } catch (DataIntegrityViolationException e) {
            // two unlocks by the same tourist at the same time: the database decides, the loser gets BR9's answer
            throw new ActiveTripException(userEmail);
        }
    }

    @Transactional(readOnly = true)
    public List<TripDto> list(String userEmail) {
        return trips.findByUserEmailOrderByStartedAtDesc(userEmail).stream()
                .map(TripDto::from)
                .toList();
    }

    /** One of the caller's trips; another tourist's trip is refused (US3.4). */
    @Transactional(readOnly = true)
    public TripDto get(String userEmail, Long tripId) {
        Trip trip = trips.findById(tripId).orElseThrow(() -> new TripNotFoundException(tripId));
        if (!trip.getUserEmail().equals(userEmail)) {
            throw new NotYourTripException(tripId);
        }
        return TripDto.from(trip);
    }

    /**
     * Ends only the caller's active trip and returns its vehicle to a safe locked state. The trip can end only
     * where the vehicle is at a hub that has space (US3.3: BR4, BR3); otherwise it stays active. Its overtime is
     * charged as it ends (BR5).
     */
    @Transactional
    public TripDto finish(String userEmail, Long tripId) {
        Trip trip = trips.findByIdForUpdate(tripId)
                .orElseThrow(() -> new TripNotFoundException(tripId));
        if (!trip.getUserEmail().equals(userEmail)) {
            throw new NotYourTripException(tripId);
        }
        if (trip.getEndedAt() != null) {
            throw new TripAlreadyEndedException(tripId);
        }

        Vehicle vehicle = vehicles.findByCodeForUpdate(trip.getVehicleCode())
                .orElseThrow(() -> new VehicleNotFoundException(trip.getVehicleCode()));
        if (vehicle.getStatus() != VehicleStatus.IN_USE && vehicle.getStatus() != VehicleStatus.MAINTENANCE) {
            throw new VehicleNotAvailableException(vehicle.getCode());
        }

        parking.park(vehicle);

        VehicleStatus previous = vehicle.getStatus();
        if (previous == VehicleStatus.IN_USE) {
            VehicleStatus next = vehicle.getBatteryLevel() < minBattery
                    || (vehicle.getFault() != null && !vehicle.getFault().isBlank())
                    ? VehicleStatus.MAINTENANCE
                    : VehicleStatus.AVAILABLE;
            vehicle.setStatus(next);
            if (next != previous) {
                vehicles.recordStatusChange(vehicle.getCode(), previous.name(), next.name(), "TRANSITION", clock.instant());
            }
        }
        vehicle.setLocked(true);
        // the trip keeps today's maximum, so changing it later never alters this trip's overtime (BR5)
        trip.finish(clock.instant(), overtime.currentMaxMinutes());
        overtime.chargeFor(trip);
        return TripDto.from(trip);
    }
}
