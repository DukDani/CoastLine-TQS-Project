package pt.ua.coastline.season;

public class SeasonPeriodNotFoundException extends RuntimeException {

    public SeasonPeriodNotFoundException(long id) {
        super("Season period " + id + " does not exist");
    }
}
