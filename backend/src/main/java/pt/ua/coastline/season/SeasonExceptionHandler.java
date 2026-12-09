package pt.ua.coastline.season;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = SeasonPeriodController.class)
class SeasonExceptionHandler {

    @ExceptionHandler(SeasonPeriodOverlapException.class)
    ProblemDetail handleOverlap(SeasonPeriodOverlapException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(InvalidSeasonPeriodException.class)
    ProblemDetail handleInvalid(InvalidSeasonPeriodException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(SeasonPeriodNotFoundException.class)
    ProblemDetail handleNotFound(SeasonPeriodNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }
}
