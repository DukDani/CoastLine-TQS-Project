package pt.ua.coastline.zone;

public class ZoneNotFoundException extends RuntimeException {

    public ZoneNotFoundException(String code) {
        super("Zone " + code + " does not exist");
    }
}
