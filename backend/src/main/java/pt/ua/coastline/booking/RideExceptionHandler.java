package pt.ua.coastline.booking;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import pt.ua.coastline.hub.HubFullException;
import pt.ua.coastline.hub.HubSuggestion;
import pt.ua.coastline.hub.OutsideHubException;
import pt.ua.coastline.hub.ZoneFullException;
import pt.ua.coastline.pass.NoValidPassException;
import pt.ua.coastline.pass.PaymentDeclinedException;
import pt.ua.coastline.payment.PaymentUnavailableException;
import pt.ua.coastline.trip.ActiveTripException;
import pt.ua.coastline.trip.TripController;
import pt.ua.coastline.trip.TripAlreadyEndedException;
import pt.ua.coastline.trip.NotYourTripException;
import pt.ua.coastline.trip.TripNotFoundException;
import pt.ua.coastline.trip.VehicleNotAvailableException;
import pt.ua.coastline.vehicle.VehicleNotFoundException;

/** Error answers of booking and unlocking (US3.2): 400 bad period, 403 not yours, 404 unknown, 409 not allowed now. */
@RestControllerAdvice(assignableTypes = {BookingController.class, TripController.class})
class RideExceptionHandler {

    /** US2.1: 402 when nothing the tourist bought covers the unlock, so the answer is to buy a pass. */
    @ExceptionHandler(NoValidPassException.class)
    ProblemDetail handleNoValidPass(NoValidPassException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.PAYMENT_REQUIRED, ex.getMessage());
    }

    /** BR7: 402 when the card refused the deposit of a pass's first unlock, so the vehicle stays locked. */
    @ExceptionHandler(PaymentDeclinedException.class)
    ProblemDetail handleDepositDeclined(PaymentDeclinedException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.PAYMENT_REQUIRED,
                "The deposit could not be held on your card, so the vehicle was not unlocked. " + ex.getMessage());
    }

    /** BR7: 502 when the payment provider could not hold the deposit; nothing was unlocked or charged. */
    @ExceptionHandler(PaymentUnavailableException.class)
    ProblemDetail handlePaymentUnavailable(PaymentUnavailableException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY,
                "The payment provider is not available right now, so the vehicle was not unlocked. Try again later.");
    }

    /** BR4: 409 when the vehicle is not within 30 m of a hub (or its position is unknown). */
    @ExceptionHandler(OutsideHubException.class)
    ProblemDetail handleOutsideHub(OutsideHubException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    /** BR3: 409 when the hub is full; {@code suggestedHub} is the nearest hub with space, if there is one. */
    @ExceptionHandler(HubFullException.class)
    ProblemDetail handleHubFull(HubFullException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        HubSuggestion suggestion = ex.getSuggestion();
        if (suggestion != null) {
            problem.setProperty("suggestedHub", suggestion);
        }
        if (ex instanceof ZoneFullException zoneFull) {
            // the hub has space but its zone is at today's cap (BR3, US4.1): the page says so instead of "hub full"
            problem.setProperty("fullZone", zoneFull.getZoneName());
        }
        return problem;
    }

    @ExceptionHandler(InvalidBookingPeriodException.class)
    ProblemDetail handleInvalidPeriod(InvalidBookingPeriodException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler({NotYourBookingException.class, NotYourTripException.class})
    ProblemDetail handleNotYours(RuntimeException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    @ExceptionHandler({VehicleNotFoundException.class, BookingNotFoundException.class, TripNotFoundException.class})
    ProblemDetail handleNotFound(RuntimeException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler({
        ActiveTripException.class,
        VehicleNotAvailableException.class,
        BookingOverlapException.class,
        BookingNotUnlockableException.class,
        TripAlreadyEndedException.class
    })
    ProblemDetail handleConflict(RuntimeException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }
}
