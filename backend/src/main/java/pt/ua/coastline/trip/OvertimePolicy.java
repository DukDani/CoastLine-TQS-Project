package pt.ua.coastline.trip;

import java.time.Duration;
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
        long minutes = minutes(duration);
        return minutes > maxMinutes + graceMinutes ? minutes - maxMinutes : 0;
    }

    public long overtimeCents(Duration duration) {
        return overtimeMinutes(duration) * centsPerMinute;
    }
}
