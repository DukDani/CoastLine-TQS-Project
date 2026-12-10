package pt.ua.coastline.maintenance;

import java.time.Instant;
import java.time.ZoneId;

/** Time source for ticket opening and seasonal SLA selection. */
public interface MaintenanceClock {

    Instant instant();

    ZoneId zone();
}
