package pt.ua.coastline.vehicle;

import static pt.ua.coastline.common.OpenApiConfig.TAG_VEHICLES;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/vehicles")
@RequiredArgsConstructor
@Tag(name = TAG_VEHICLES)
public class VehicleAvailabilityController {

    private final VehicleAvailabilityService service;

    /** Vehicles a tourist can book now, e.g. {@code GET /api/vehicles/available?hub=HUB-CENTRO&type=E_BIKE}. */
    @GetMapping("/available")
    @Operation(summary = "Find available vehicles",
            description = "Public (US3.1). Vehicles a tourist can unlock now, optionally at one hub and of one type. "
                    + "Only the code, type and hub of each vehicle.")
    @ApiResponse(responseCode = "200", description = "Available vehicles; empty when none match")
    @ApiResponse(responseCode = "400", description = "Unknown vehicle type")
    public List<ReservableVehicleDto> available(
            @Parameter(description = "Only vehicles at this hub", example = "HUB-CENTRO")
            @RequestParam(name = "hub", required = false) String hub,
            @Parameter(description = "Only vehicles of this type")
            @RequestParam(name = "type", required = false) VehicleType type) {
        return service.findAvailable(hub, type);
    }
}
