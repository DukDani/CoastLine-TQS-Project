package pt.ua.coastline.trip;

/** BR9: a tourist has at most one active trip. */
public class ActiveTripException extends RuntimeException {

    public ActiveTripException(String userEmail) {
        super("Tourist " + userEmail + " already has an active trip");
    }
}
