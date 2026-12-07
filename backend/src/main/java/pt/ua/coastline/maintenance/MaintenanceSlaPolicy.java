package pt.ua.coastline.maintenance;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.MonthDay;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** BR14: the SLA is chosen from the season on the date the ticket is opened. */
@Component
public class MaintenanceSlaPolicy {

    private final Clock clock;
    private final MonthDay highSeasonStart;
    private final MonthDay highSeasonEnd;

    public MaintenanceSlaPolicy(
            Clock clock,
            @Value("${coastline.maintenance.high-season-start:--06-15}") String highSeasonStart,
            @Value("${coastline.maintenance.high-season-end:--09-15}") String highSeasonEnd) {
        this.clock = clock;
        this.highSeasonStart = MonthDay.parse(highSeasonStart);
        this.highSeasonEnd = MonthDay.parse(highSeasonEnd);
    }

    public MaintenanceSlaSeason seasonAt(Instant instant) {
        LocalDate date = instant.atZone(clock.getZone()).toLocalDate();
        MonthDay monthDay = MonthDay.from(date);
        boolean highSeason = contains(monthDay);
        return highSeason ? MaintenanceSlaSeason.HIGH : MaintenanceSlaSeason.OTHER;
    }

    public int hoursFor(MaintenanceSlaSeason season) {
        return season == MaintenanceSlaSeason.HIGH ? 4 : 24;
    }

    private boolean contains(MonthDay date) {
        int comparison = highSeasonStart.compareTo(highSeasonEnd);
        if (comparison == 0) {
            return date.equals(highSeasonStart);
        }
        if (comparison < 0) {
            return !date.isBefore(highSeasonStart) && !date.isAfter(highSeasonEnd);
        }
        return !date.isBefore(highSeasonStart) || !date.isAfter(highSeasonEnd);
    }
}
