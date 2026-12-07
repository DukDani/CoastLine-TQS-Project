package pt.ua.coastline.hub;

/** BR4: a trip ends only at a hub, so the vehicle must be within 30 m of one. */
public class OutsideHubException extends RuntimeException {

    public OutsideHubException(String vehicleCode, boolean positionUnknown) {
        super(positionUnknown
                ? "Vehicle " + vehicleCode + " has no known position, so the trip cannot end at a hub"
                : "Vehicle " + vehicleCode + " is more than " + (int) HubParkingService.MAX_DISTANCE_METERS
                        + " m from every hub: a trip can only end at a hub");
    }
}
