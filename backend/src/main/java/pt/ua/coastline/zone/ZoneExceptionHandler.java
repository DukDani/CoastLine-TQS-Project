package pt.ua.coastline.zone;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = ZoneController.class)
class ZoneExceptionHandler {

    @ExceptionHandler(DuplicateZoneException.class)
    ProblemDetail handleDuplicate(DuplicateZoneException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(ZoneNotFoundException.class)
    ProblemDetail handleNotFound(ZoneNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }
}
