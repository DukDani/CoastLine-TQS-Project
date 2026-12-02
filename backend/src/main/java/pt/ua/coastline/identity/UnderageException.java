package pt.ua.coastline.identity;

/** BR1: users under {@value SignUpService#MINIMUM_AGE} cannot register. */
public class UnderageException extends RuntimeException {

    public UnderageException() {
        super("You must be at least " + SignUpService.MINIMUM_AGE + " to sign up");
    }
}
