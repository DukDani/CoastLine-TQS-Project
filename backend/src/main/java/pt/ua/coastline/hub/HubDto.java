package pt.ua.coastline.hub;

/** A hub; {@code zoneCode} is the zone whose seasonal cap also applies to it, or null (US4.1, BR3). */
public record HubDto(String code, String name, double latitude, double longitude, int capacity, String zoneCode) {

    public static HubDto from(Hub hub) {
        return new HubDto(hub.getCode(), hub.getName(), hub.getLatitude(), hub.getLongitude(), hub.getCapacity(),
                hub.getZoneCode());
    }
}
