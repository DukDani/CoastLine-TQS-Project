package pt.ua.coastline.identity;

public class AccountNotFoundException extends RuntimeException {

    public AccountNotFoundException(String email) {
        super("There is no account with the email " + email);
    }
}
