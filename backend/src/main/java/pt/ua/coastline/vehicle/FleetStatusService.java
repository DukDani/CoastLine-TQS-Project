package pt.ua.coastline.vehicle;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.coastline.hub.Hub;
import pt.ua.coastline.hub.HubRepository;

/**
 * US5.1: fleet status per hub. Open maintenance tickets are not included yet (they arrive with US6.1).
 * The fleet is small (hundreds of vehicles), so the counting is done in memory.
 */
@Service
@RequiredArgsConstructor
public class FleetStatusService {

    private final HubRepository hubs;
    private final VehicleRepository vehicles;

    @Transactional(readOnly = true)
    public List<HubFleetStatusDto> fleetStatus() {
        Map<String, List<Vehicle>> vehiclesByHub = vehicles.findAll().stream()
                .filter(v -> v.getHubCode() != null)
                .collect(Collectors.groupingBy(Vehicle::getHubCode));
        return hubs.findAllByOrderByCodeAsc().stream()
                .map(hub -> toStatus(hub, vehiclesByHub.getOrDefault(hub.getCode(), List.of())))
                .toList();
    }

    private static HubFleetStatusDto toStatus(Hub hub, List<Vehicle> hubVehicles) {
        Map<VehicleStatus, Integer> counts = new EnumMap<>(VehicleStatus.class);
        for (VehicleStatus status : VehicleStatus.values()) {
            counts.put(status, 0);
        }
        hubVehicles.forEach(v -> counts.merge(v.getStatus(), 1, Integer::sum));
        return new HubFleetStatusDto(hub.getCode(), hub.getName(), hub.getCapacity(), counts);
    }
}
