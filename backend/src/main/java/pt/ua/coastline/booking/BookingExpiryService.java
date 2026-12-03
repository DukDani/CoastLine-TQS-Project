package pt.ua.coastline.booking;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.coastline.vehicle.Vehicle;
import pt.ua.coastline.vehicle.VehicleRepository;
import pt.ua.coastline.vehicle.VehicleStatus;

/** BR11: unstarted bookings expire 15 minutes after their start time and free the vehicle (Spec 3.3). */
@Service
@RequiredArgsConstructor
@Slf4j
public class BookingExpiryService {

    private final BookingRepository bookings;
    private final VehicleRepository vehicles;
    private final Clock clock;

    @Scheduled(
            initialDelayString = "${coastline.booking.expiry-check-interval:PT1M}",
            fixedDelayString = "${coastline.booking.expiry-check-interval:PT1M}")
    @Transactional
    public int expireOverdue() {
        Instant limit = clock.instant().minus(Booking.EXPIRY_AFTER_START);
        List<Booking> due = bookings.findDueForUpdate(BookingStatus.BOOKED, limit);
        for (Booking booking : due) {
            booking.markExpired();
            releaseVehicleIfNoMoreBookings(booking.getVehicleCode());
        }
        if (!due.isEmpty()) {
            log.info("Expired {} unstarted booking(s)", due.size());
        }
        return due.size();
    }

    /** RESERVED goes back to AVAILABLE (BR13) only when no other booking still holds the vehicle. */
    private void releaseVehicleIfNoMoreBookings(String vehicleCode) {
        Vehicle vehicle = vehicles.findByCodeForUpdate(vehicleCode).orElse(null);
        if (vehicle != null
                && vehicle.getStatus() == VehicleStatus.RESERVED
                && !bookings.existsByVehicleCodeAndStatus(vehicleCode, BookingStatus.BOOKED)) {
            vehicle.setStatus(VehicleStatus.AVAILABLE);
            vehicles.recordStatusChange(vehicleCode, VehicleStatus.RESERVED.name(), VehicleStatus.AVAILABLE.name(),
                    "TRANSITION", clock.instant());
        }
    }
}
