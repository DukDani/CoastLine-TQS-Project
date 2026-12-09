package pt.ua.coastline.hub;

import static pt.ua.coastline.common.OpenApiConfig.TAG_SEASONAL_RULES;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** US4.1: which hubs a zone's cap applies to, for municipality managers and admins. */
@RestController
@RequestMapping("/api/zones/{zoneCode}/hubs/{hubCode}")
@RequiredArgsConstructor
@Tag(name = TAG_SEASONAL_RULES)
@SecurityRequirement(name = "bearerAuth")
public class HubZoneController {

    private static final String WHO = "MUNICIPALITY_MANAGER or ADMIN (US4.1). ";
    private static final String NO_TOKEN = "No token, or an invalid or expired one";
    private static final String WRONG_ROLE = "The caller is not a MUNICIPALITY_MANAGER or ADMIN";

    private final HubZoneService service;

    @PutMapping
    @Operation(summary = "Put a hub into a zone",
            description = WHO + "From now on a trip ending at the hub also needs room under the zone's cap for "
                    + "today's season (BR3). A hub is in at most one zone, so this moves it from any other.")
    @ApiResponse(responseCode = "200", description = "The hub, now in the zone")
    @ApiResponse(responseCode = "401", description = NO_TOKEN)
    @ApiResponse(responseCode = "403", description = WRONG_ROLE)
    @ApiResponse(responseCode = "404", description = "No zone or no hub with this code")
    public HubDto putIntoZone(@Parameter(description = "Zone code", example = "BEACH") @PathVariable String zoneCode,
            @Parameter(description = "Hub code", example = "HUB-PORTO") @PathVariable String hubCode) {
        return service.putIntoZone(zoneCode, hubCode);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Take a hub out of a zone",
            description = WHO + "The hub keeps only its own capacity (BR3).")
    @ApiResponse(responseCode = "204", description = "The hub is in no zone")
    @ApiResponse(responseCode = "401", description = NO_TOKEN)
    @ApiResponse(responseCode = "403", description = WRONG_ROLE)
    @ApiResponse(responseCode = "404", description = "No hub with this code, or it is not in this zone")
    public void takeOutOfZone(@Parameter(description = "Zone code", example = "BEACH") @PathVariable String zoneCode,
            @Parameter(description = "Hub code", example = "HUB-PORTO") @PathVariable String hubCode) {
        service.takeOutOfZone(zoneCode, hubCode);
    }
}
