package pt.ua.coastline.hub;

/** BR3: a trip cannot end at a hub that is at its capacity. */
public class HubFullException extends RuntimeException {

    private final transient HubSuggestion suggestion;

    public HubFullException(String hubCode, HubSuggestion suggestion) {
        super("Hub " + hubCode + " is full" + (suggestion == null
                ? ". No other hub has space"
                : ". Nearest hub with space: " + suggestion.code() + " (" + suggestion.name() + ", "
                        + suggestion.distanceMeters() + " m away)"));
        this.suggestion = suggestion;
    }

    /** The nearest other hub with space, or {@code null} when every hub is full. */
    public HubSuggestion getSuggestion() {
        return suggestion;
    }
}
