package pt.ua.coastline.bdd;

import java.time.Instant;
import java.time.ZoneId;
import java.util.concurrent.atomic.AtomicReference;
import pt.ua.coastline.maintenance.MaintenanceClock;

public class MutableMaintenanceClock implements MaintenanceClock {

    private final AtomicReference<Instant> instant = new AtomicReference<>(Instant.now());
    private final ZoneId zone = ZoneId.of("Europe/Lisbon");

    public void setInstant(Instant value) {
        instant.set(value);
    }

    @Override
    public Instant instant() {
        return instant.get();
    }

    @Override
    public ZoneId zone() {
        return zone;
    }
}
