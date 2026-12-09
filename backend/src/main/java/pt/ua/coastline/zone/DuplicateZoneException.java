package pt.ua.coastline.zone;

public class DuplicateZoneException extends RuntimeException {

    public DuplicateZoneException(String code) {
        super("Zone " + code + " already exists");
    }
}
