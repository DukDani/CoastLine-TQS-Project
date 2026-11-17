package pt.ua.coastline.simulator;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sim")
public record SimulatorProperties(
        boolean enabled,
        long intervalMs,
        String exchange,
        double faultProbability,
        int drainPerTick,
        List<SimulatedVehicle> vehicles) {

    public record SimulatedVehicle(String code, String hub) {
    }
}
