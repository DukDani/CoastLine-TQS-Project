package pt.ua.coastline.simulator;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import pt.ua.coastline.simulator.SimulatorProperties.SimulatedVehicle;

class FleetSimulatorTest {

    private final RabbitTemplate rabbit = mock(RabbitTemplate.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-17T10:00:00Z"), ZoneOffset.UTC);

    private static SimulatorProperties props(boolean enabled) {
        return new SimulatorProperties(enabled, 1000, "fleet.telemetry", 0.0, 2, List.of(
                new SimulatedVehicle("EB-001", "HUB-CENTRO"),
                new SimulatedVehicle("ES-001", "HUB-ESTACAO")));
    }

    @Test
    void publishesOneMessagePerVehiclePerTick() {
        var sim = new FleetSimulator(rabbit, props(true), new FixedRandom(0.5), clock);

        sim.tick();

        verify(rabbit).convertAndSend(eq("fleet.telemetry"), eq("vehicle.EB-001.telemetry"), any(TelemetryMessage.class));
        verify(rabbit).convertAndSend(eq("fleet.telemetry"), eq("vehicle.ES-001.telemetry"), any(TelemetryMessage.class));
    }

    @Test
    void vehiclesStartAtTheirHubSoATripCanEndThere() {
        var sim = new FleetSimulator(rabbit, props(true), new FixedRandom(0.5), clock);

        sim.tick();

        var captor = org.mockito.ArgumentCaptor.forClass(TelemetryMessage.class);
        verify(rabbit, times(2)).convertAndSend(eq("fleet.telemetry"), any(String.class), captor.capture());
        for (TelemetryMessage msg : captor.getAllValues()) {
            String hub = msg.vehicleCode().equals("EB-001") ? "HUB-CENTRO" : "HUB-ESTACAO";
            double[] position = FleetSimulator.HUB_POSITIONS.get(hub);
            org.junit.jupiter.api.Assertions.assertEquals(position[0], msg.lat(), 0.0003);
            org.junit.jupiter.api.Assertions.assertEquals(position[1], msg.lon(), 0.0003);
        }
    }

    @Test
    void doesNothingWhenDisabled() {
        var sim = new FleetSimulator(rabbit, props(false), new FixedRandom(0.5), clock);

        sim.tick();

        verify(rabbit, never()).convertAndSend(any(String.class), any(String.class), any(Object.class));
    }

    @Test
    void multipleTicksPublishRepeatedly() {
        var sim = new FleetSimulator(rabbit, props(true), new FixedRandom(0.5), clock);

        sim.tick();
        sim.tick();

        verify(rabbit, times(4)).convertAndSend(eq("fleet.telemetry"), any(String.class), any(TelemetryMessage.class));
    }
}
