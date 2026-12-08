package pt.ua.coastline.dashboard;

import java.time.Instant;

/**
 * A trip with its duration and cost so far: the cost is the overtime (BR5), since the pass pays for the ride. For the
 * active trip both run until now.
 */
public record DashboardTripDto(
        Long id,
        String vehicleCode,
        Instant startedAt,
        Instant endedAt,
        long durationMinutes,
        long overtimeMinutes,
        long costCents) {
}
