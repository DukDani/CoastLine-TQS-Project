package pt.ua.coastline.maintenance;

public class MaintenanceTechnicianNotFoundException extends RuntimeException {

    public MaintenanceTechnicianNotFoundException(String email) {
        super("Technician " + email + " does not exist");
    }
}
