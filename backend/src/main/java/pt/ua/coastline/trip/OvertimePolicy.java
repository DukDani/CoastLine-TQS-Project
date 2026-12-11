package pt.ua.coastline.trip;

import java.time.Duration;
import java.util.function.IntSupplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import pt.ua.coastline.rules.TripRulesService;

/**
 * BR5: a trip may last the maximum duration the municipality manager sets (US4.2, 120 minutes by default). One that
 * runs more than {@code graceMinutes} past it is charged {@code centsPerMinute} for every minute beyond the maximum;
 * a started minute counts as a whole one. The maximum is read each time, so a change applies at once.
 */
@Component
public class OvertimePolicy {

    private final IntSupplier maxMinutes;
    private final long graceMinutes;
    private final long centsPerMinute;

    @Autowired
    public OvertimePolicy(
            TripRulesService rules,
            @Value("${coastline.trips.overtime-grace-minutes:5}") long graceMinutes,
            @Value("${coastline.trips.overtime-cents-per-minute:20}") long centsPerMinute) {
        this(rules::maxTripMinutes, graceMinutes, centsPerMinute);
    }

    /** A fixed maximum, for tests. */
    public OvertimePolicy(int maxMinutes, long graceMinutes, long centsPerMinute) {
        this(() -> maxMinutes, graceMinutes, centsPerMinute);
    }

    private OvertimePolicy(IntSupplier maxMinutes, long graceMinutes, long centsPerMinute) {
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
        long max = maxMinutes.getAsInt();
        long minutes = minutes(duration);
        return minutes > max + graceMinutes ? minutes - max : 0;
    }

    public long overtimeCents(Duration duration) {
        return overtimeMinutes(duration) * centsPerMinute;
    }
}
