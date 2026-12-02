package pt.ua.coastline.identity;

public class RoleNotAssignableException extends RuntimeException {

    public RoleNotAssignableException(Role role) {
        super("The role " + role + " cannot be assigned");
    }
}
