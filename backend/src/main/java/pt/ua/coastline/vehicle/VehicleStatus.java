package pt.ua.coastline.vehicle;

public enum VehicleStatus {
    AVAILABLE,
    RESERVED,
    IN_USE,
    MAINTENANCE,
    RETIRED,
    INACTIVE;

    /**
     * Business rule BR13: the only valid lifecycle transitions (Product Specification 3.3).
     * {@code RETIRED} is final, and a state never "transitions" to itself.
     */
    public boolean canTransitionTo(VehicleStatus target) {
        return switch (this) {
            case AVAILABLE -> target == RESERVED || target == IN_USE || target == MAINTENANCE || target == INACTIVE;
            case RESERVED -> target == IN_USE || target == AVAILABLE;
            case IN_USE -> target == AVAILABLE || target == MAINTENANCE;
            case MAINTENANCE -> target == AVAILABLE || target == RETIRED;
            case INACTIVE -> target == AVAILABLE || target == RETIRED;
            case RETIRED -> false;
        };
    }
}
