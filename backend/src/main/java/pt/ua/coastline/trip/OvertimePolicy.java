package pt.ua.coastline.trip;

import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * BR5: a trip may last {@code maxMinutes}. One that runs more than {@code graceMinutes} past it is charged
 * {@code centsPerMinute} for every minute beyond {@code maxMinutes}; a started minute counts as a whole one.
 * The maximum becomes the municipality's setting in US4.2.
 */
@Component
public class OvertimePolicy {

    private final long maxMinutes;
    private final long graceMinutes;
    private final long centsPerMinute;

    public OvertimePolicy(
            @Value("${coastline.trips.max-duration-minutes:120}") long maxMinutes,
            @Value("${coastline.trips.overtime-grace-minutes:5}") long graceMinutes,
            @Value("${coastline.trips.overtime-cents-per-minute:20}") long centsPerMinute) {
        this.maxMinutes = maxMinutes;
        this.graceMinutes = graceMinutes;
        this.centsPerMinute = centsPerMinute;
    }

    /** Whole minutes of a trip, a started minute counting as one. */
    public static long minutes(Duration duration) {
        long seconds = Math.max(0, duration.getSeconds());
        return (seconds + 59) / 60;
    }

    /** Minutes that are charged as overtime: none within the maximum and its grace period. */
    public long overtimeMinutes(Duration duration) {
        return overtimeMinutes(duration, Duration.ofMinutes(maxMinutes));
    }

    public long overtimeCents(Duration duration) {
        return overtimeMinutes(duration) * centsPerMinute;
    }

    /**
     * Overtime of a trip that may have been started from a booking: it may last the maximum, or until the booking
     * ends if that is sooner (BR5). {@code bookedUntil} is empty for a trip that was not booked.
     */
    public long overtimeMinutes(Instant startedAt, Instant endedAt, Instant bookedUntil) {
        Duration allowed = Duration.ofMinutes(maxMinutes);
        if (bookedUntil != null) {
            Duration untilBookingEnds = Duration.between(startedAt, bookedUntil);
            allowed = untilBookingEnds.isNegative() ? Duration.ZERO : min(allowed, untilBookingEnds);
        }
        return overtimeMinutes(Duration.between(startedAt, endedAt), allowed);
    }

    public long centsFor(long overtimeMinutes) {
        return overtimeMinutes * centsPerMinute;
    }

    /** Every started minute beyond {@code allowed} once the grace period is over, none within it. */
    private long overtimeMinutes(Duration duration, Duration allowed) {
        long beyond = minutes(duration.minus(allowed));
        return beyond > graceMinutes ? beyond : 0;
    }

    private static Duration min(Duration a, Duration b) {
        return a.compareTo(b) <= 0 ? a : b;
    }
}
