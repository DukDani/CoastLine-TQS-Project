package pt.ua.coastline.hub;

import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.coastline.common.GeoDistance;
import pt.ua.coastline.vehicle.Vehicle;
import pt.ua.coastline.vehicle.VehicleRepository;
import pt.ua.coastline.vehicle.VehicleStatus;
import pt.ua.coastline.zone.Zone;
import pt.ua.coastline.zone.ZoneCaps;
import pt.ua.coastline.zone.ZoneRepository;

/**
 * US3.3: where a trip may end. BR4: the vehicle's last known position must be within 30 m of a hub. BR3: that hub
 * must have space, and if it is in a zone (US4.1) the zone must be under its cap for today's season (BR8). A hub's
 * occupancy is the vehicles assigned to it that are not on a trip; a zone's is the same over all its hubs.
 */
@Service
@RequiredArgsConstructor
public class HubParkingService {

    /** BR4. A vehicle exactly this far away is still at the hub. */
    public static final double MAX_DISTANCE_METERS = 30;

    private final HubRepository hubs;
    private final VehicleRepository vehicles;
    private final ZoneRepository zones;
    private final ZoneCaps zoneCaps;

    /**
     * Checks BR4 and BR3 for a vehicle that is about to end its trip and, if it may, assigns it to the hub it is at.
     * The hub's row is locked first, then its zone's, so two vehicles ending at the last free space of a hub or of a
     * zone take turns and the second one is refused. Every caller locks in that order, so they cannot deadlock.
     */
    @Transactional
    public void park(Vehicle vehicle) {
        if (vehicle.getLatitude() == null || vehicle.getLongitude() == null) {
            throw new OutsideHubException(vehicle.getCode(), true);
        }
        double latitude = vehicle.getLatitude();
        double longitude = vehicle.getLongitude();
        List<Hub> all = hubs.findAllByOrderByCodeAsc();
        Hub nearest = all.stream()
                .min(Comparator.comparingDouble(hub -> distance(hub, latitude, longitude)))
                .orElseThrow(() -> new OutsideHubException(vehicle.getCode(), false));
        if (distance(nearest, latitude, longitude) > MAX_DISTANCE_METERS) {
            throw new OutsideHubException(vehicle.getCode(), false);
        }
        Hub hub = hubs.findByCodeForUpdate(nearest.getCode())
                .orElseThrow(() -> new OutsideHubException(vehicle.getCode(), false));
        if (hubIsFull(hub)) {
            throw new HubFullException(hub.getCode(), suggestionFor(all, hub, latitude, longitude));
        }
        if (hub.getZoneCode() != null) {
            Zone zone = zones.findByCodeForUpdate(hub.getZoneCode())
                    .orElseThrow(() -> new IllegalStateException("Hub " + hub.getCode() + " is in an unknown zone"));
            ZoneCaps.ZoneCapOnDate cap = zoneCaps.capToday(zone.getCode());
            if (parkedIn(zone.getCode()) >= cap.maxVehicles()) {
                throw new ZoneFullException(hub.getCode(), zone.getName(), cap.season(), cap.maxVehicles(),
                        suggestionFor(all, hub, latitude, longitude));
            }
        }
        vehicle.setHubCode(hub.getCode());
    }

    private boolean hasNoSpace(Hub hub) {
        return hubIsFull(hub) || (hub.getZoneCode() != null && zoneIsFull(hub.getZoneCode()));
    }

    private boolean hubIsFull(Hub hub) {
        return vehicles.countByHubCodeAndStatusNot(hub.getCode(), VehicleStatus.IN_USE) >= hub.getCapacity();
    }

    private boolean zoneIsFull(String zoneCode) {
        return parkedIn(zoneCode) >= zoneCaps.capToday(zoneCode).maxVehicles();
    }

    private long parkedIn(String zoneCode) {
        return vehicles.countInZoneWithStatusNot(zoneCode, VehicleStatus.IN_USE);
    }

    private HubSuggestion suggestionFor(List<Hub> all, Hub full, double latitude, double longitude) {
        return all.stream()
                .filter(hub -> !hub.getCode().equals(full.getCode()))
                .sorted(Comparator.comparingDouble(hub -> distance(hub, latitude, longitude)))
                .filter(hub -> !hasNoSpace(hub))
                .findFirst()
                .map(hub -> new HubSuggestion(hub.getCode(), hub.getName(),
                        Math.round(distance(hub, latitude, longitude))))
                .orElse(null);
    }

    private static double distance(Hub hub, double latitude, double longitude) {
        return GeoDistance.meters(latitude, longitude, hub.getLatitude(), hub.getLongitude());
    }
}
