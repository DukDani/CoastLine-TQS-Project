package pt.ua.coastline.hub;

public class HubNotInZoneException extends RuntimeException {

    public HubNotInZoneException(String hubCode, String zoneCode) {
        super("Hub " + hubCode + " is not in zone " + zoneCode);
    }
}
