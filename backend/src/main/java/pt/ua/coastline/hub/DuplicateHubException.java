package pt.ua.coastline.hub;

public class DuplicateHubException extends RuntimeException {

    public DuplicateHubException(String code) {
        super("Hub " + code + " already exists");
    }
}
