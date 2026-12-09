package pt.ua.coastline.zone;

import java.util.List;
import pt.ua.coastline.season.Season;

/**
 * A zone as the municipality manager sees it: its caps, today's season and cap, how many vehicles are parked in it
 * now (those on a trip excluded) and its hubs.
 */
public record ZoneDto(String code, String name, SeasonCaps caps, Season seasonToday, int capToday, long parkedNow,
        List<String> hubCodes) {
}
