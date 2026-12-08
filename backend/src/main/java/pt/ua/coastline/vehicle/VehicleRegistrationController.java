package pt.ua.coastline.vehicle;

import static pt.ua.coastline.common.OpenApiConfig.TAG_FLEET;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/vehicles")
@RequiredArgsConstructor
@Tag(name = TAG_FLEET)
public class VehicleRegistrationController {

    private final VehicleRegistrationService service;

    /** Registers a vehicle as AVAILABLE. 201 on success, 409 if the code exists, 400 if the hub is unknown or the body invalid. */
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a vehicle",
            description = "OPERATOR or ADMIN. Adds a vehicle to an existing hub; it starts AVAILABLE.")
    @ApiResponse(responseCode = "201", description = "Vehicle registered")
    @ApiResponse(responseCode = "400", description = "Unknown hub, or an invalid body")
    @ApiResponse(responseCode = "401", description = "No token, or an invalid or expired one")
    @ApiResponse(responseCode = "403", description = "The caller is not an OPERATOR or ADMIN")
    @ApiResponse(responseCode = "409", description = "A vehicle with this code already exists")
    public VehicleDto register(@Valid @RequestBody VehicleRegistrationRequest request) {
        return service.register(request);
    }
}
