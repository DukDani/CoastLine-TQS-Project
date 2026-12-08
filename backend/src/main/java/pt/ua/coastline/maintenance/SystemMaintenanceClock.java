package pt.ua.coastline.maintenance;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import org.springframework.stereotype.Component;

@Component
public record SystemMaintenanceClock(Clock clock) implements MaintenanceClock {

    @Override
    public Instant instant() {
        return clock.instant();
    }

    @Override
    public ZoneId zone() {
        return clock.getZone();
    }
}
