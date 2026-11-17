package pt.ua.coastline.simulator;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class VehicleStateTest {

    private static final Instant NOW = Instant.parse("2026-11-17T10:00:00Z");
    /** nextDouble() = 0.99: no unlock, no fault. */
    private static final FixedRandom NEVER = new FixedRandom(0.99);
    /** nextDouble() = 0.0: always unlock, always fault (when probability > 0). */
    private static final FixedRandom ALWAYS = new FixedRandom(0.0);

    @Test
    void lockedVehicleChargesAndReportsHub() {
        var state = new VehicleState("EB-001", "HUB-CENTRO", 50, 40.0, -8.0);

        TelemetryMessage msg = state.tick(NEVER, NOW, 2, 0.0);

        assertThat(msg.lockState()).isEqualTo("LOCKED");
        assertThat(msg.batteryLevel()).isEqualTo(51);
        assertThat(msg.hubCode()).isEqualTo("HUB-CENTRO");
        assertThat(msg.timestamp()).isEqualTo(NOW);
        assertThat(msg.fault()).isNull();
    }

    @Test
    void chargingIsCappedAt100() {
        var state = new VehicleState("EB-001", "HUB-CENTRO", 100, 40.0, -8.0);

        assertThat(state.tick(NEVER, NOW, 2, 0.0).batteryLevel()).isEqualTo(100);
    }

    @Test
    void unlockedVehicleDrains() {
        var state = new VehicleState("EB-001", "HUB-CENTRO", 50, 40.0, -8.0);
        state.tick(ALWAYS, NOW, 2, 0.0); // unlocks (and drains)

        assertThat(state.locked()).isFalse();
        assertThat(state.battery()).isEqualTo(48);
    }

    @Test
    void emptyBatteryForcesLock() {
        var state = new VehicleState("EB-001", "HUB-CENTRO", 1, 40.0, -8.0);

        TelemetryMessage msg = state.tick(ALWAYS, NOW, 5, 0.0);

        assertThat(msg.batteryLevel()).isZero();
        assertThat(msg.lockState()).isEqualTo("LOCKED");
    }

    @Test
    void faultIsInjectedWhenProbabilityHits() {
        var state = new VehicleState("EB-001", "HUB-CENTRO", 80, 40.0, -8.0);

        TelemetryMessage msg = state.tick(ALWAYS, NOW, 2, 1.0);

        assertThat(msg.fault()).isIn(VehicleState.FAULTS);
    }

    @Test
    void routingKeyFollowsContract() {
        assertThat(TelemetryMessage.routingKey("ES-002")).isEqualTo("vehicle.ES-002.telemetry");
    }
}
