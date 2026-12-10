package pt.ua.coastline.hub;

public class HubNotFoundException extends RuntimeException {

    public HubNotFoundException(String code) {
        super("Hub " + code + " does not exist");
    }
}
