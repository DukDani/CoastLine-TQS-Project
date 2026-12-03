package pt.ua.coastline.vehicle;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = VehicleRegistrationController.class)
class VehicleRegistrationExceptionHandler {

    @ExceptionHandler(DuplicateVehicleException.class)
    ProblemDetail handleDuplicate(DuplicateVehicleException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(UnknownHubException.class)
    ProblemDetail handleUnknownHub(UnknownHubException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }
}
