package pt.ua.coastline.pass;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = PassController.class)
class PassExceptionHandler {

    /** 402: the card was refused and nothing was bought. */
    @ExceptionHandler(PaymentDeclinedException.class)
    ProblemDetail handleDeclined(PaymentDeclinedException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.PAYMENT_REQUIRED, ex.getMessage());
    }
}
