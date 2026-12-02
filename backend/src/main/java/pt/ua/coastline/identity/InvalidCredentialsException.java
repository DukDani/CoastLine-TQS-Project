package pt.ua.coastline.identity;

/** Same message for an unknown email and a wrong password, so the API does not reveal which emails exist. */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Invalid email or password");
    }
}
