package pt.ua.coastline.zone;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.coastline.season.Season;
import pt.ua.coastline.season.SeasonCalendar;
import pt.ua.coastline.vehicle.VehicleRepository;
import pt.ua.coastline.vehicle.VehicleStatus;

/** US4.1: the municipality manager defines zones and their vehicle cap in each season (BR3, BR8). */
@Service
@RequiredArgsConstructor
public class ZoneService {

    private final ZoneRepository zones;
    private final ZoneCapRepository caps;
    private final SeasonCalendar calendar;
    private final VehicleRepository vehicles;

    @Transactional(readOnly = true)
    public List<ZoneDto> list() {
        Season today = calendar.currentSeason();
        return zones.findAllByOrderByCodeAsc().stream().map(zone -> toDto(zone, today)).toList();
    }

    @Transactional
    public ZoneDto create(ZoneRequest request) {
        if (zones.existsByCode(request.code())) {
            throw new DuplicateZoneException(request.code());
        }
        Zone zone;
        try {
            // saveAndFlush so the UNIQUE violation of a concurrent request surfaces here, inside this try
            zone = zones.saveAndFlush(new Zone(request.code(), request.name()));
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateZoneException(request.code());
        }
        for (Season season : Season.values()) {
            caps.save(new ZoneCap(zone.getCode(), season, request.caps().of(season)));
        }
        return toDto(zone, calendar.currentSeason());
    }

    @Transactional
    public ZoneDto change(String code, ZoneChangeRequest request) {
        Zone zone = zones.findByCode(code).orElseThrow(() -> new ZoneNotFoundException(code));
        zone.rename(request.name());
        Map<Season, ZoneCap> current = caps.findByKeyZoneCode(code).stream()
                .collect(Collectors.toMap(ZoneCap::getSeason, Function.identity()));
        for (Season season : Season.values()) {
            int maxVehicles = request.caps().of(season);
            ZoneCap cap = current.get(season);
            if (cap == null) {
                caps.save(new ZoneCap(code, season, maxVehicles));
            } else {
                cap.change(maxVehicles);
            }
        }
        return toDto(zone, calendar.currentSeason());
    }

    /** BR12: the zone's own speed limit, or none so it follows the limit for other roads (US4.2). */
    @Transactional
    public void changeSpeedLimit(String code, Integer speedLimitKmh) {
        Zone zone = zones.findByCode(code).orElseThrow(() -> new ZoneNotFoundException(code));
        zone.changeSpeedLimit(speedLimitKmh);
    }

    private ZoneDto toDto(Zone zone, Season today) {
        SeasonCaps seasonCaps = SeasonCaps.from(caps.findByKeyZoneCode(zone.getCode()));
        return new ZoneDto(zone.getCode(), zone.getName(), seasonCaps, today, seasonCaps.of(today),
                vehicles.countInZoneWithStatusNot(zone.getCode(), VehicleStatus.IN_USE),
                zones.findHubCodes(zone.getCode()));
    }
}
