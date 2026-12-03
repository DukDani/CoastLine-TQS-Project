package pt.ua.coastline.trip;

public class TripAlreadyEndedException extends RuntimeException {

    public TripAlreadyEndedException(Long id) {
        super("Trip " + id + " has already ended");
    }
}
