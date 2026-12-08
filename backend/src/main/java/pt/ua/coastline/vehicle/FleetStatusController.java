package pt.ua.coastline.vehicle;

import static pt.ua.coastline.common.OpenApiConfig.TAG_VEHICLES;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/fleet")
@RequiredArgsConstructor
@Tag(name = TAG_VEHICLES)
public class FleetStatusController {

    private final FleetStatusService service;

    /** Number of vehicles in each state, per hub. */
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/status")
    @Operation(summary = "Fleet status per hub", description = "Private - OPERATOR or ADMIN. How many vehicles each hub has in each status.")
    @ApiResponse(responseCode = "200", description = "One entry per hub")
    @ApiResponse(responseCode = "401", description = "No token, or an invalid or expired one")
    @ApiResponse(responseCode = "403", description = "The caller is not an OPERATOR or ADMIN")
    public List<HubFleetStatusDto> status() {
        return service.fleetStatus();
    }
}
