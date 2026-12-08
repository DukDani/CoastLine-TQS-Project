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
@RequestMapping("/api/vehicles")
@RequiredArgsConstructor
@Tag(name = TAG_VEHICLES)
public class VehicleController {

    private final VehicleService service;

    @SecurityRequirement(name = "bearerAuth")
    @GetMapping
    @Operation(summary = "List the whole fleet",
            description = "Private - OPERATOR, ADMIN or TECHNICIAN. Every vehicle with its status, battery, hub, last telemetry and any fault.")
    @ApiResponse(responseCode = "200", description = "All vehicles")
    @ApiResponse(responseCode = "401", description = "No token, or an invalid or expired one")
    @ApiResponse(responseCode = "403", description = "The caller is not an OPERATOR, ADMIN or TECHNICIAN")
    public List<VehicleDto> list() {
        return service.listVehicles();
    }
}
