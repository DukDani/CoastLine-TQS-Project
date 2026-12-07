package pt.ua.coastline.maintenance;

public class MaintenanceTicketAlreadyClosedException extends RuntimeException {

    public MaintenanceTicketAlreadyClosedException(long id) {
        super("Maintenance ticket " + id + " is already closed");
    }
}
