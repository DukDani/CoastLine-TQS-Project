package pt.ua.coastline.trip;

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

@RestController
@RequestMapping("/api/trips")
@RequiredArgsConstructor
public class TripController {

    private final TripService service;

    /** Lists the authenticated tourist's trip history, newest first. */
    @GetMapping
    public List<TripDto> list(@AuthenticationPrincipal Jwt token) {
        return service.list(token.getSubject());
    }

    /** One of the caller's trips: 404 when unknown, 403 when it belongs to another tourist. */
    @GetMapping("/{id}")
    public TripDto get(@AuthenticationPrincipal Jwt token, @PathVariable("id") Long id) {
        return service.get(token.getSubject(), id);
    }

    /** Tourist action (the token's subject is the tourist). 404 unknown vehicle, 409 not available or BR9. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TripDto unlockNow(@AuthenticationPrincipal Jwt token, @Valid @RequestBody TripRequest request) {
        return service.unlockNow(token.getSubject(), request.vehicleCode());
    }

    /** Ends an active trip owned by the caller and locks the vehicle. */
    @PostMapping("/{id}/end")
    public TripDto finish(@AuthenticationPrincipal Jwt token, @PathVariable("id") Long id) {
        return service.finish(token.getSubject(), id);
    }
}
