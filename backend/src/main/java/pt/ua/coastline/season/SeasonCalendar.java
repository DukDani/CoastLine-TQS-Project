package pt.ua.coastline.season;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * BR8: the one season a date belongs to, from the calendar the municipality configures. Periods cannot overlap (the
 * database refuses it, see V15), so a date is in at most one period; a date outside every period is LOW.
 */
@Service
@RequiredArgsConstructor
public class SeasonCalendar {

    private final SeasonPeriodRepository periods;
    private final Clock clock;

    @Transactional(readOnly = true)
    public Season seasonOn(LocalDate date) {
        List<SeasonPeriod> covering = periods.findCovering(date);
        if (covering.size() > 1) {
            // Only reachable if the no-overlap constraint is dropped; failing loudly beats guessing a price or a cap.
            throw new IllegalStateException("Season periods overlap on " + date);
        }
        return covering.isEmpty() ? Season.LOW : covering.getFirst().getSeason();
    }

    /**
     * Today's season, where "today" is the date in the town (the clock's zone). It calls {@link #seasonOn} through
     * {@code this}, which skips the proxy, so it declares the same read-only transaction itself.
     */
    @Transactional(readOnly = true)
    public Season currentSeason() {
        return seasonOn(LocalDate.now(clock));
    }
}
