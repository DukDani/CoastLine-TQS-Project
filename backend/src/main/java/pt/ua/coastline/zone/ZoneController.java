package pt.ua.coastline.zone;

import static pt.ua.coastline.common.OpenApiConfig.TAG_SEASONAL_RULES;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** US4.1: zones and their vehicle cap per season, for municipality managers and admins. */
@RestController
@RequestMapping("/api/zones")
@RequiredArgsConstructor
@Tag(name = TAG_SEASONAL_RULES)
@SecurityRequirement(name = "bearerAuth")
public class ZoneController {

    private static final String WHO = "MUNICIPALITY_MANAGER or ADMIN (US4.1). ";
    private static final String NO_TOKEN = "No token, or an invalid or expired one";
    private static final String WRONG_ROLE = "The caller is not a MUNICIPALITY_MANAGER or ADMIN";

    private final ZoneService service;

    @GetMapping
    @Operation(summary = "List the zones and their caps",
            description = WHO + "Each zone with its cap in every season, today's season and cap (BR8), how many "
                    + "vehicles are parked in it now (those on a trip excluded) and its hubs.")
    @ApiResponse(responseCode = "200", description = "The zones, by code")
    @ApiResponse(responseCode = "401", description = NO_TOKEN)
    @ApiResponse(responseCode = "403", description = WRONG_ROLE)
    public List<ZoneDto> list() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a zone",
            description = WHO + "A zone needs a cap for every season. A trip cannot end at a hub of the zone when "
                    + "the zone holds its cap for today's season (BR3).")
    @ApiResponse(responseCode = "201", description = "Zone added, with no hubs yet")
    @ApiResponse(responseCode = "400", description = "Missing field, a code that is not upper-case letters, digits and "
            + "dashes, or a cap below 1")
    @ApiResponse(responseCode = "401", description = NO_TOKEN)
    @ApiResponse(responseCode = "403", description = WRONG_ROLE)
    @ApiResponse(responseCode = "409", description = "A zone with this code already exists")
    public ZoneDto create(@Valid @RequestBody ZoneRequest request) {
        return service.create(request);
    }

    @PutMapping("/{code}")
    @Operation(summary = "Change a zone's name and caps",
            description = WHO + "Replaces the cap of every season. Lowering a cap below what is parked now moves no "
                    + "vehicle; trips simply cannot end in the zone until it is under the cap again (BR3).")
    @ApiResponse(responseCode = "200", description = "Zone changed")
    @ApiResponse(responseCode = "400", description = "Missing field, or a cap below 1")
    @ApiResponse(responseCode = "401", description = NO_TOKEN)
    @ApiResponse(responseCode = "403", description = WRONG_ROLE)
    @ApiResponse(responseCode = "404", description = "No zone with this code")
    public ZoneDto change(@Parameter(description = "Zone code", example = "BEACH") @PathVariable String code,
            @Valid @RequestBody ZoneChangeRequest request) {
        return service.change(code, request);
    }

    @PutMapping("/{code}/speed-limit")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Set a zone's speed limit",
            description = "MUNICIPALITY_MANAGER or ADMIN (US4.2). 5 to 25 km/h (BR12). An empty limit makes the zone "
                    + "follow the limit for other roads; GET /api/rules shows the limit that applies.")
    @ApiResponse(responseCode = "204", description = "Speed limit changed")
    @ApiResponse(responseCode = "400", description = "A limit outside 5 to 25 km/h")
    @ApiResponse(responseCode = "401", description = NO_TOKEN)
    @ApiResponse(responseCode = "403", description = WRONG_ROLE)
    @ApiResponse(responseCode = "404", description = "No zone with this code")
    public void changeSpeedLimit(@Parameter(description = "Zone code", example = "BEACH") @PathVariable String code,
            @Valid @RequestBody SpeedLimitRequest request) {
        service.changeSpeedLimit(code, request.speedLimitKmh());
    }
}
