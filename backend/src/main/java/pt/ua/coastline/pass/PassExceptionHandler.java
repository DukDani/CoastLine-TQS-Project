package pt.ua.coastline.pass;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import pt.ua.coastline.payment.PaymentUnavailableException;

@RestControllerAdvice(assignableTypes = PassController.class)
class PassExceptionHandler {

    /** 402: the card was refused and nothing was bought. */
    @ExceptionHandler(PaymentDeclinedException.class)
    ProblemDetail handleDeclined(PaymentDeclinedException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.PAYMENT_REQUIRED, ex.getMessage());
    }

    /** 502: the payment provider could not decide, so nothing was charged and nothing was bought. */
    @ExceptionHandler(PaymentUnavailableException.class)
    ProblemDetail handleUnavailable(PaymentUnavailableException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY,
                "The payment provider is not available right now. Nothing was charged; try again later.");
    }
}
