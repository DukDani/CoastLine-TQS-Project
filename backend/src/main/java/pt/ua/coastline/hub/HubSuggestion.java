package pt.ua.coastline.hub;

/** The nearest hub that still has space, offered when the hub where a trip should end is full (BR3). */
public record HubSuggestion(String code, String name, long distanceMeters) {
}
