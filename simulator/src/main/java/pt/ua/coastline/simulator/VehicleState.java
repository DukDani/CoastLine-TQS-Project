package pt.ua.coastline.simulator;

import java.time.Instant;
import java.util.List;
import java.util.random.RandomGenerator;

/** Mutable simulated state of one vehicle; {@link #tick} advances it one step. */
public class VehicleState {

    static final List<String> FAULTS = List.of("BRAKE_FAILURE", "FLAT_TYRE", "MOTOR_OVERHEAT", "LOCK_JAMMED");
    static final double UNLOCK_PROBABILITY = 0.05;
    static final double LOCK_PROBABILITY = 0.20;
    static final int CHARGE_PER_TICK = 1;
    /** Width of the random movement while unlocked: +/- 0.0002 degrees is at most about 28 m. */
    static final double MOVE_JITTER_DEGREES = 0.0004;

    private final String code;
    private final String hub;
    private final double baseLat;
    private final double baseLon;
    private int battery;
    private boolean locked = true;

    public VehicleState(String code, String hub, int initialBattery, double baseLat, double baseLon) {
        this.code = code;
        this.hub = hub;
        this.battery = initialBattery;
        this.baseLat = baseLat;
        this.baseLon = baseLon;
    }

    /**
     * Advances one simulation step: unlocked (in use) vehicles drain battery and move;
     * locked vehicles parked at a hub slowly charge. Faults are injected with the given probability.
     */
    public TelemetryMessage tick(RandomGenerator random, Instant now, int drainPerTick, double faultProbability) {
        if (locked && random.nextDouble() < UNLOCK_PROBABILITY && battery > 0) {
            locked = false;
        } else if (!locked && random.nextDouble() < LOCK_PROBABILITY) {
            locked = true;
        }

        if (locked) {
            battery = Math.min(100, battery + CHARGE_PER_TICK);
        } else {
            battery = Math.max(0, battery - drainPerTick);
            if (battery == 0) {
                locked = true;
            }
        }

        String fault = random.nextDouble() < faultProbability
                ? FAULTS.get(random.nextInt(FAULTS.size()))
                : null;

        // A ride stays within about 25 m of the hub, so ending the trip is accepted there (BR4, 30 m).
        double jitter = locked ? 0 : MOVE_JITTER_DEGREES;
        double lat = baseLat + (random.nextDouble() - 0.5) * jitter;
        double lon = baseLon + (random.nextDouble() - 0.5) * jitter;

        return new TelemetryMessage(
                code, now, battery, locked ? "LOCKED" : "UNLOCKED", locked ? hub : null, lat, lon, fault);
    }

    public String code() {
        return code;
    }

    public int battery() {
        return battery;
    }

    public boolean locked() {
        return locked;
    }
}
