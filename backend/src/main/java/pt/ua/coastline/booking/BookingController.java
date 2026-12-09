package pt.ua.coastline.booking;

import static pt.ua.coastline.common.OpenApiConfig.TAG_BOOKINGS;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pt.ua.coastline.trip.TripDto;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
@Tag(name = TAG_BOOKINGS)
@ApiResponse(responseCode = "401", description = "No token, or an invalid or expired one")
@ApiResponse(responseCode = "403", description = "The caller is not a TOURIST")
public class BookingController {

    private final BookingService service;

    /** Lists only the authenticated tourist's reservations, newest start time first. */
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping
    @Operation(summary = "List my bookings",
            description = "TOURIST. Only the caller's bookings, newest start first, including expired and unlocked ones.")
    @ApiResponse(responseCode = "200", description = "The caller's bookings")
    public List<BookingDto> list(@AuthenticationPrincipal Jwt token) {
        return service.list(token.getSubject());
    }

    /** Book for later. 400 bad period, 404 unknown vehicle, 409 vehicle not available or overlapping booking. */
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Book a vehicle for later",
            description = "TOURIST (US3.2). Reserves a vehicle for a future interval. A vehicle has at most one "
                    + "booking for any moment (BR10); it must be AVAILABLE or RESERVED, with enough battery (BR2) and no fault.")
    @ApiResponse(responseCode = "201", description = "Booking created")
    @ApiResponse(responseCode = "400", description = "The interval does not start in the future or ends before it starts, or the body is invalid")
    @ApiResponse(responseCode = "404", description = "No vehicle has this code")
    @ApiResponse(responseCode = "409", description = "The vehicle cannot be booked, or another booking overlaps the interval (BR10)")
    public BookingDto book(@AuthenticationPrincipal Jwt token, @Valid @RequestBody BookingRequest request) {
        return service.book(token.getSubject(), request);
    }

    /** Unlock a booking, which starts the trip. 403 not the booker, 404 unknown, 409 too early, expired or BR9. */
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/{id}/unlock")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Unlock my booking",
            description = "TOURIST (US3.2). Starts the trip with the booked vehicle, from the booking's start until "
                    + "it expires (BR11). A tourist has at most one active trip (BR9). It uses a valid pass or an unused "
                    + "single trip (US2.1, BR6).")
    @ApiResponse(responseCode = "201", description = "Trip started")
    @ApiResponse(responseCode = "402", description = "No valid pass or single trip: buy one first (US2.1)")
    @ApiResponse(responseCode = "403", description = "The booking belongs to another tourist, or the caller is not a TOURIST")
    @ApiResponse(responseCode = "404", description = "No booking has this id")
    @ApiResponse(responseCode = "409", description = "Too early, expired or already used (BR11), the vehicle is not "
            + "available, or the caller already has an active trip (BR9)")
    public TripDto unlock(@AuthenticationPrincipal Jwt token,
            @Parameter(description = "Id of the booking", example = "7") @PathVariable("id") Long id) {
        return service.unlock(token.getSubject(), id);
    }
}
