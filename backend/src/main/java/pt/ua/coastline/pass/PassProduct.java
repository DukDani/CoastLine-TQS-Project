package pt.ua.coastline.pass;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/** What a tourist can buy (US2.1): one trip, or a pass valid for a number of calendar days (BR6). */
public enum PassProduct {
    SINGLE_TRIP(0),
    DAY(1),
    THREE_DAY(3),
    SEVEN_DAY(7);

    private final int days;

    PassProduct(int days) {
        this.days = days;
    }

    /** Calendar days the pass covers, counting the day of its first unlock; 0 for a single trip. */
    public int days() {
        return days;
    }

    public boolean isSingleTrip() {
        return this == SINGLE_TRIP;
    }

    /**
     * BR6: a pass runs from its first unlock until 23:59 on its last day in the town, not for whole periods of 24 h.
     * A day pass ends the same day, a 3-day pass two days later. The result is the last second it can be used.
     */
    public Instant lastValidMoment(Instant firstUnlock, ZoneId zone) {
        if (isSingleTrip()) {
            throw new IllegalStateException("A single trip has no validity period: it covers one trip");
        }
        ZonedDateTime lastDay = firstUnlock.atZone(zone).plusDays(days - 1L);
        return lastDay.toLocalDate().atTime(LAST_SECOND).atZone(zone).toInstant();
    }

    private static final LocalTime LAST_SECOND = LocalTime.of(23, 59, 59);
}
