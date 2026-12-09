package pt.ua.coastline.trip;

import static pt.ua.coastline.common.OpenApiConfig.TAG_TRIPS;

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

@RestController
@RequestMapping("/api/trips")
@RequiredArgsConstructor
@Tag(name = TAG_TRIPS)
@ApiResponse(responseCode = "401", description = "No token, or an invalid or expired one")
@ApiResponse(responseCode = "403", description = "The caller is not a TOURIST")
public class TripController {

    private final TripService service;

    /** Lists the authenticated tourist's trip history, newest first. */
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping
    @Operation(summary = "List my trips", description = "TOURIST. Only the caller's trips, newest first.")
    @ApiResponse(responseCode = "200", description = "The caller's trips")
    public List<TripDto> list(@AuthenticationPrincipal Jwt token) {
        return service.list(token.getSubject());
    }

    /** One of the caller's trips: 404 when unknown, 403 when it belongs to another tourist. */
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/{id}")
    @Operation(summary = "Read one of my trips",
            description = "TOURIST (US3.4). Only the caller's own trips; another tourist's trip is refused.")
    @ApiResponse(responseCode = "200", description = "The trip")
    @ApiResponse(responseCode = "403", description = "The trip belongs to another tourist, or the caller is not a TOURIST")
    @ApiResponse(responseCode = "404", description = "No trip has this id")
    public TripDto get(@AuthenticationPrincipal Jwt token,
            @Parameter(description = "Id of the trip", example = "42") @PathVariable("id") Long id) {
        return service.get(token.getSubject(), id);
    }

    /** Tourist action (the token's subject is the tourist). 404 unknown vehicle, 409 not available or BR9. */
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Unlock a vehicle now",
            description = "TOURIST. Starts a trip right away. The vehicle must be AVAILABLE, with enough battery "
                    + "(BR2) and no fault; a tourist has at most one active trip (BR9). It uses a valid pass or an unused "
                    + "single trip (US2.1, BR6).")
    @ApiResponse(responseCode = "201", description = "Trip started; the vehicle is IN_USE")
    @ApiResponse(responseCode = "400", description = "Vehicle code missing")
    @ApiResponse(responseCode = "402", description = "No valid pass or single trip: buy one first (US2.1)")
    @ApiResponse(responseCode = "404", description = "No vehicle has this code")
    @ApiResponse(responseCode = "409", description = "The vehicle is not available, or the caller already has an active trip (BR9)")
    public TripDto unlockNow(@AuthenticationPrincipal Jwt token, @Valid @RequestBody TripRequest request) {
        return service.unlockNow(token.getSubject(), request.vehicleCode());
    }

    /** Ends an active trip owned by the caller and locks the vehicle. */
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/{id}/end")
    @Operation(summary = "End my trip at a hub",
            description = "TOURIST (US3.3). Ends the caller's active trip and locks the vehicle. The vehicle must be "
                    + "within 30 m of a hub (BR4) that has a free space (BR3) and, if the hub is in a zone, the zone "
                    + "must be under its cap for today's season (BR3, US4.1). When the hub or its zone is full the "
                    + "answer is 409 with `suggestedHub`, the nearest hub with space (and `fullZone` when it is the "
                    + "zone); the trip stays active.")
    @ApiResponse(responseCode = "200", description = "Trip ended; the vehicle is parked at the hub")
    @ApiResponse(responseCode = "403", description = "The trip belongs to another tourist, or the caller is not a TOURIST")
    @ApiResponse(responseCode = "404", description = "No trip has this id")
    @ApiResponse(responseCode = "409", description = "Already ended, more than 30 m from every hub (BR4), or the hub or "
            + "its zone is full (BR3, with `suggestedHub`, and `fullZone` for a zone)")
    public TripDto finish(@AuthenticationPrincipal Jwt token,
            @Parameter(description = "Id of the trip", example = "42") @PathVariable("id") Long id) {
        return service.finish(token.getSubject(), id);
    }
}
