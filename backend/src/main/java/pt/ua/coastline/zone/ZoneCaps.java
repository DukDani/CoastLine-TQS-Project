package pt.ua.coastline.zone;

import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.coastline.season.Season;
import pt.ua.coastline.season.SeasonCalendar;

/** BR3 and BR8: how many vehicles a zone may hold on a date, following that date's season. */
@Service
@RequiredArgsConstructor
public class ZoneCaps {

    private final SeasonCalendar calendar;
    private final ZoneCapRepository caps;

    /** The zone's cap in the season of the date. Every zone has a cap for every season; a gap is a setup error. */
    @Transactional(readOnly = true)
    public ZoneCapOnDate capOn(String zoneCode, LocalDate date) {
        return capIn(zoneCode, calendar.seasonOn(date));
    }

    /** The zone's cap in today's season, where "today" is the date in the town. */
    @Transactional(readOnly = true)
    public ZoneCapOnDate capToday(String zoneCode) {
        return capIn(zoneCode, calendar.currentSeason());
    }

    private ZoneCapOnDate capIn(String zoneCode, Season season) {
        int maxVehicles = caps.findByKeyZoneCodeAndKeySeason(zoneCode, season)
                .map(ZoneCap::getMaxVehicles)
                .orElseThrow(() -> new IllegalStateException("Zone " + zoneCode + " has no " + season + " cap"));
        return new ZoneCapOnDate(zoneCode, season, maxVehicles);
    }

    /** A zone's cap and the season it comes from. */
    public record ZoneCapOnDate(String zoneCode, Season season, int maxVehicles) {
    }
}
