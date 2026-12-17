package pt.ua.coastline.rules;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.coastline.zone.Zone;
import pt.ua.coastline.zone.ZoneRepository;

/** US4.2: reads and changes the town's maximum trip duration (BR5) and speed limits (BR12). */
@Service
@RequiredArgsConstructor
public class TripRulesService {

    private final TripRulesRepository rules;
    private final ZoneRepository zones;

    /** The one row the migration creates (V17). */
    @Transactional(readOnly = true)
    public TripRules current() {
        return rules.findById(TripRules.ID)
                .orElseThrow(() -> new IllegalStateException("The trip_rules row is missing (see V17)"));
    }

    @Transactional(readOnly = true)
    public int maxTripMinutes() {
        return current().getMaxTripMinutes();
    }

    @Transactional(readOnly = true)
    public TripRulesDto rules() {
        return toDto(current());
    }

    @Transactional
    public TripRulesDto change(TripRulesRequest request) {
        TripRules current = current();
        current.change(request.maxTripDurationMinutes(), request.defaultSpeedLimitKmh());
        return toDto(current);
    }

    private TripRulesDto toDto(TripRules current) {
        int roads = current.getDefaultSpeedLimitKmh();
        List<ZoneSpeedLimitDto> limits = zones.findAllByOrderByCodeAsc().stream()
                .map(zone -> limitOf(zone, roads))
                .toList();
        return new TripRulesDto(current.getMaxTripMinutes(), roads, limits);
    }

    private static ZoneSpeedLimitDto limitOf(Zone zone, int roads) {
        Integer own = zone.getSpeedLimitKmh();
        return new ZoneSpeedLimitDto(zone.getCode(), zone.getName(), own != null ? own : roads, own != null);
    }
}
