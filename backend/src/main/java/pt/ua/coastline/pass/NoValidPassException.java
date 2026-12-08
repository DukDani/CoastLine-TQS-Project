package pt.ua.coastline.pass;

/** The tourist has nothing that covers an unlock now: no unused single trip and no pass within its validity. */
public class NoValidPassException extends RuntimeException {

    public NoValidPassException(String userEmail) {
        super("No valid pass or single trip for " + userEmail + ": buy one to unlock a vehicle");
    }
}
