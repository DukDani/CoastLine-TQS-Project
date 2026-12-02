package pt.ua.coastline.identity;

public class EmailAlreadyRegisteredException extends RuntimeException {

    public EmailAlreadyRegisteredException(String email) {
        super("The email " + email + " is already registered");
    }
}
