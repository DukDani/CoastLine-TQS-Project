package pt.ua.coastline.maintenance;

public class MaintenanceTicketNotAssignedException extends RuntimeException {
    public MaintenanceTicketNotAssignedException(long id) {
        super("Maintenance ticket " + id + " is not assigned to this technician");
    }
}
