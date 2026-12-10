package pt.ua.coastline.vehicle;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** US3.1: the vehicles a tourist can book, optionally narrowed by hub and type. */
@Service
public class VehicleAvailabilityService {

    private final VehicleRepository repository;
    private final int minBattery;

    /** The minimum battery is business rule BR2, shared with the telemetry module. */
    public VehicleAvailabilityService(
            VehicleRepository repository,
            @Value("${coastline.telemetry.low-battery-threshold:15}") int minBattery) {
        this.repository = repository;
        this.minBattery = minBattery;
    }

    /**
     * A vehicle is offered only if it is AVAILABLE and its battery is at or above the minimum (BR2).
     * The fleet is small (hundreds of vehicles), so hub and type are filtered in memory.
     */
    @Transactional(readOnly = true)
    public List<ReservableVehicleDto> findAvailable(String hubCode, VehicleType type) {
        return repository
                .findByStatusAndBatteryLevelGreaterThanEqualOrderByCodeAsc(VehicleStatus.AVAILABLE, minBattery)
                .stream()
                .filter(v -> v.getFault() == null || v.getFault().isBlank())
                .filter(v -> hubCode == null || hubCode.isBlank() || hubCode.equals(v.getHubCode()))
                .filter(v -> type == null || v.getType() == type)
                .map(ReservableVehicleDto::from)
                .toList();
    }
}
