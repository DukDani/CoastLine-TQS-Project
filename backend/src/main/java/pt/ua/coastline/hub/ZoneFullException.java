package pt.ua.coastline.hub;

import pt.ua.coastline.season.Season;

/**
 * BR3: the hub has space, but its zone already holds as many vehicles as the municipality allows in today's season.
 * It is answered like a full hub, with the nearest hub that has space.
 */
public class ZoneFullException extends HubFullException {

    private final String zoneName;

    public ZoneFullException(String hubCode, String zoneName, Season season, int maxVehicles, HubSuggestion suggestion) {
        super(suggestion, "Hub " + hubCode + " is in the " + zoneName + " zone, which is at its " + season
                + " season cap of " + maxVehicles + " vehicles");
        this.zoneName = zoneName;
    }

    public String getZoneName() {
        return zoneName;
    }
}
