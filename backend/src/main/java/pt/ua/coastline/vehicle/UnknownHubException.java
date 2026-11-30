package pt.ua.coastline.vehicle;

public class UnknownHubException extends RuntimeException {

    public UnknownHubException(String hubCode) {
        super("Hub " + hubCode + " does not exist");
    }
}
