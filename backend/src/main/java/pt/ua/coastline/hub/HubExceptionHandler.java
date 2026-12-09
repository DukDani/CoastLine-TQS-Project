package pt.ua.coastline.hub;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import pt.ua.coastline.zone.ZoneNotFoundException;

@RestControllerAdvice(assignableTypes = {HubController.class, HubZoneController.class})
class HubExceptionHandler {

    @ExceptionHandler(DuplicateHubException.class)
    ProblemDetail handleDuplicate(DuplicateHubException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler({HubNotFoundException.class, HubNotInZoneException.class, ZoneNotFoundException.class})
    ProblemDetail handleNotFound(RuntimeException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }
}
