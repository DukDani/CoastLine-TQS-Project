package pt.ua.coastline.identity;

public class AdminRoleLockedException extends RuntimeException {

    public AdminRoleLockedException() {
        super("An admin account keeps its role");
    }
}
