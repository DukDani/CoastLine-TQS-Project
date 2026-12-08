package pt.ua.coastline.vehicle;

import static pt.ua.coastline.common.OpenApiConfig.TAG_FLEET;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/vehicles")
@RequiredArgsConstructor
@Tag(name = TAG_FLEET)
public class VehicleLifecycleController {

    private final VehicleLifecycleService service;

    @SecurityRequirement(name = "bearerAuth")
    @PutMapping("/{code}/status")
    @Operation(summary = "Change a vehicle's status",
            description = "OPERATOR or ADMIN. Only the lifecycle transitions of BR13 are allowed: AVAILABLE to "
                    + "RESERVED, IN_USE, MAINTENANCE or INACTIVE; RESERVED to IN_USE or AVAILABLE; IN_USE to "
                    + "AVAILABLE or MAINTENANCE; MAINTENANCE or INACTIVE to AVAILABLE or RETIRED. RETIRED is final.")
    @ApiResponse(responseCode = "200", description = "The vehicle with its new status")
    @ApiResponse(responseCode = "400", description = "Status missing or unknown")
    @ApiResponse(responseCode = "401", description = "No token, or an invalid or expired one")
    @ApiResponse(responseCode = "403", description = "The caller is not an OPERATOR or ADMIN")
    @ApiResponse(responseCode = "404", description = "No vehicle has this code")
    @ApiResponse(responseCode = "409", description = "The transition is not allowed (BR13)")
    public VehicleDto changeStatus(
            @Parameter(description = "Code of the vehicle", example = "EB-001") @PathVariable("code") String code,
            @Valid @RequestBody StatusChangeRequest request) {
        return service.changeStatus(code, request.status());
    }
}
