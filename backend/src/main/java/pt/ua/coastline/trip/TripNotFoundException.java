package pt.ua.coastline.trip;

public class TripNotFoundException extends RuntimeException {

    public TripNotFoundException(Long id) {
        super("Trip " + id + " does not exist");
    }
}
