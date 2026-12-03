package pt.ua.coastline.hub;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = HubController.class)
class HubExceptionHandler {

    @ExceptionHandler(DuplicateHubException.class)
    ProblemDetail handleDuplicate(DuplicateHubException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }
}
