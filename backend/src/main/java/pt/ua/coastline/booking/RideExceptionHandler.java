package pt.ua.coastline.booking;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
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
