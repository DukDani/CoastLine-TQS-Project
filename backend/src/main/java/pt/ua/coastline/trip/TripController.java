package pt.ua.coastline.trip;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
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

    /** Tourist action (the token's subject is the tourist). 404 unknown vehicle, 409 not available or BR9. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TripDto unlockNow(@AuthenticationPrincipal Jwt token, @Valid @RequestBody TripRequest request) {
        return service.unlockNow(token.getSubject(), request.vehicleCode());
    }
}
