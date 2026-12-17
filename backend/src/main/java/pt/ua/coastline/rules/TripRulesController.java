package pt.ua.coastline.rules;

import static pt.ua.coastline.common.OpenApiConfig.TAG_SEASONAL_RULES;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** US4.2: the maximum trip duration (BR5) and speed limits (BR12). Anyone reads them; managers change them. */
@RestController
@RequestMapping("/api/rules")
@RequiredArgsConstructor
@Tag(name = TAG_SEASONAL_RULES)
public class TripRulesController {

    private final TripRulesService service;

    @GetMapping
    @Operation(summary = "Read the town's trip rules",
            description = "Public (US4.2). The maximum trip duration (BR5), the speed limit for roads outside every "
                    + "zone and each zone's speed limit (BR12); a zone without its own limit follows the one for other "
                    + "roads.")
    @ApiResponse(responseCode = "200", description = "The rules")
    public TripRulesDto rules() {
        return service.rules();
    }

    @PutMapping
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Change the maximum trip duration and the speed limit for other roads",
            description = "MUNICIPALITY_MANAGER or ADMIN (US4.2). The maximum trip duration is 30 to 480 minutes; "
                    + "trips longer than it by more than the grace period are charged overtime (BR5). The speed limit "
                    + "is 5 to 25 km/h and applies to roads outside every zone and to zones without their own (BR12).")
    @ApiResponse(responseCode = "200", description = "Rules changed")
    @ApiResponse(responseCode = "400", description = "Missing field, a duration outside 30 to 480 minutes or a limit "
            + "outside 5 to 25 km/h")
    @ApiResponse(responseCode = "401", description = "No token, or an invalid or expired one")
    @ApiResponse(responseCode = "403", description = "The caller is not a MUNICIPALITY_MANAGER or ADMIN")
    public TripRulesDto change(@Valid @RequestBody TripRulesRequest request) {
        return service.change(request);
    }
}
