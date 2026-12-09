package pt.ua.coastline.dashboard;

import static pt.ua.coastline.common.OpenApiConfig.TAG_TRIPS;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Tag(name = TAG_TRIPS)
@ApiResponse(responseCode = "401", description = "No token, or an invalid or expired one")
@ApiResponse(responseCode = "403", description = "The caller is not a TOURIST")
public class DashboardController {

    private final TouristDashboardService service;

    /** US3.4: the caller's own trips, passes and charges; there is no way to ask for another tourist's. */
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping
    @Operation(summary = "My dashboard",
            description = "TOURIST (US3.4). The caller's active and past trips with their duration and overtime cost "
                    + "(BR5: 120 min, then EUR 0.20 a minute after a 5 min grace), the current pass, and every charge: "
                    + "passes, the EUR 20 deposit held while a pass runs (BR7) and overtime, in euro cents. The total "
                    + "charged leaves out the deposit.")
    @ApiResponse(responseCode = "200", description = "The caller's dashboard")
    public TouristDashboardDto mine(@AuthenticationPrincipal Jwt token) {
        return service.dashboardOf(token.getSubject());
    }
}
