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

    /** Minutes charged as overtime under the current maximum: none within it and its grace period. */
    public long overtimeMinutes(Duration duration) {
        return overtimeMinutes(duration, null);
    }

    /**
     * Minutes charged as overtime under the maximum a trip recorded when it ended (BR5), or the current one when it
     * recorded none (a trip still going, or one that ended before the maximum was kept).
     */
    public long overtimeMinutes(Duration duration, Integer recordedMaxMinutes) {
        long max = recordedMaxMinutes != null ? recordedMaxMinutes : maxMinutes.getAsInt();
        long minutes = minutes(duration);
        return minutes > max + graceMinutes ? minutes - max : 0;
    }

    public long overtimeCents(Duration duration) {
        return overtimeCents(duration, null);
    }

    public long overtimeCents(Duration duration, Integer recordedMaxMinutes) {
        return overtimeMinutes(duration, recordedMaxMinutes) * centsPerMinute;
    }

    /** The maximum in force now, which a trip keeps when it ends. */
    public int currentMaxMinutes() {
        return maxMinutes.getAsInt();
    }
}
