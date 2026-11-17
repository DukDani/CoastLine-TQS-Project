package pt.ua.coastline.simulator;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.SplittableRandom;
import java.util.random.RandomGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class FleetSimulator {

    private static final Logger log = LoggerFactory.getLogger(FleetSimulator.class);
    private static final double CITY_LAT = 40.6405;
    private static final double CITY_LON = -8.6538;

    private final RabbitTemplate rabbitTemplate;
    private final SimulatorProperties props;
    private final RandomGenerator random;
    private final Clock clock;
    private final List<VehicleState> fleet;

    @Autowired
    public FleetSimulator(RabbitTemplate rabbitTemplate, SimulatorProperties props) {
        // SplittableRandom is in java.base; RandomGenerator.getDefault() needs the jdk.random
        // provider, which is missing in the runtime image.
        this(rabbitTemplate, props, new SplittableRandom(), Clock.systemUTC());
    }

    FleetSimulator(RabbitTemplate rabbitTemplate, SimulatorProperties props, RandomGenerator random, Clock clock) {
        this.rabbitTemplate = rabbitTemplate;
        this.props = props;
        this.random = random;
        this.clock = clock;
        this.fleet = props.vehicles().stream()
                .map(v -> new VehicleState(
                        v.code(),
                        v.hub(),
                        60 + random.nextInt(41),
                        CITY_LAT + (random.nextDouble() - 0.5) * 0.02,
                        CITY_LON + (random.nextDouble() - 0.5) * 0.02))
                .toList();
    }

    @Scheduled(fixedRateString = "${sim.interval-ms:2000}", initialDelay = 3000)
    public void tick() {
        if (!props.enabled()) {
            return;
        }
        Instant now = clock.instant();
        for (VehicleState vehicle : fleet) {
            TelemetryMessage msg = vehicle.tick(random, now, props.drainPerTick(), props.faultProbability());
            rabbitTemplate.convertAndSend(props.exchange(), TelemetryMessage.routingKey(msg.vehicleCode()), msg);
            if (msg.fault() != null) {
                log.info("Vehicle {} reported fault {}", msg.vehicleCode(), msg.fault());
            }
        }
        log.debug("Published telemetry for {} vehicles", fleet.size());
    }

    List<VehicleState> fleet() {
        return fleet;
    }
}
