package pt.ua.coastline.season;

import java.time.Clock;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** BR8: the one season a date belongs to, from the calendar the municipality configures. */
@Service
@RequiredArgsConstructor
public class SeasonCalendar {

    private final SeasonPeriodRepository periods;
    private final Clock clock;

    @Transactional(readOnly = true)
    public Season seasonOn(LocalDate date) {
        Season season = Season.LOW;
        for (SeasonPeriod period : periods.findCovering(date)) {
            if (period.getSeason().outranks(season)) {
                season = period.getSeason();
            }
        }
        return season;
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
