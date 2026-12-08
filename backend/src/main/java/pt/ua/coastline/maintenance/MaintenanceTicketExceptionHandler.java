package pt.ua.coastline.maintenance;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import pt.ua.coastline.vehicle.VehicleNotFoundException;

@RestControllerAdvice(assignableTypes = MaintenanceTicketController.class)
class MaintenanceTicketExceptionHandler {

    @ExceptionHandler(VehicleNotFoundException.class)
    ProblemDetail handleVehicleNotFound(VehicleNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(MaintenanceTechnicianNotFoundException.class)
    ProblemDetail handleTechnicianNotFound(MaintenanceTechnicianNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(InvalidMaintenanceVehicleStateException.class)
    ProblemDetail handleInvalidVehicleState(InvalidMaintenanceVehicleStateException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

}
