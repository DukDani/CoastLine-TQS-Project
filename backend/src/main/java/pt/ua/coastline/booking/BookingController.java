package pt.ua.coastline.booking;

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
public class BookingController {

    private final BookingService service;

    /** Lists only the authenticated tourist's reservations, newest start time first. */
    @GetMapping
    public List<BookingDto> list(@AuthenticationPrincipal Jwt token) {
        return service.list(token.getSubject());
    }

    /** Book for later. 400 bad period, 404 unknown vehicle, 409 vehicle not available or overlapping booking. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingDto book(@AuthenticationPrincipal Jwt token, @Valid @RequestBody BookingRequest request) {
        return service.book(token.getSubject(), request);
    }

    /** Unlock a booking, which starts the trip. 403 not the booker, 404 unknown, 409 too early, expired or BR9. */
    @PostMapping("/{id}/unlock")
    @ResponseStatus(HttpStatus.CREATED)
    public TripDto unlock(@AuthenticationPrincipal Jwt token, @PathVariable("id") Long id) {
        return service.unlock(token.getSubject(), id);
    }
}
