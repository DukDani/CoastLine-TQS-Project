package pt.ua.coastline.maintenance;

public class MaintenanceTicketNotFoundException extends RuntimeException {

    public MaintenanceTicketNotFoundException(long id) {
        super("Maintenance ticket " + id + " does not exist");
    }
}
