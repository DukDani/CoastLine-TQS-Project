package pt.ua.coastline.hub;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.coastline.zone.ZoneNotFoundException;
import pt.ua.coastline.zone.ZoneRepository;

/**
 * US4.1: the municipality manager puts hubs into zones, so the zone's seasonal cap applies to them (BR3). A hub is in
 * at most one zone; putting it into another moves it.
 */
@Service
@RequiredArgsConstructor
public class HubZoneService {

    private final HubRepository hubs;
    private final ZoneRepository zones;

    @Transactional
    public HubDto putIntoZone(String zoneCode, String hubCode) {
        if (!zones.existsByCode(zoneCode)) {
            throw new ZoneNotFoundException(zoneCode);
        }
        Hub hub = hubs.findByCode(hubCode).orElseThrow(() -> new HubNotFoundException(hubCode));
        hub.moveToZone(zoneCode);
        return HubDto.from(hub);
    }

    @Transactional
    public void takeOutOfZone(String zoneCode, String hubCode) {
        Hub hub = hubs.findByCode(hubCode).orElseThrow(() -> new HubNotFoundException(hubCode));
        if (!zoneCode.equals(hub.getZoneCode())) {
            throw new HubNotInZoneException(hubCode, zoneCode);
        }
        hub.moveToZone(null);
    }
}
