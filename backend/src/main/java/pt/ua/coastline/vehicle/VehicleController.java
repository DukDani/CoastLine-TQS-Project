package pt.ua.coastline.vehicle;

import static pt.ua.coastline.common.OpenApiConfig.TAG_VEHICLES;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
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

    @GetMapping
    @Operation(summary = "List the whole fleet",
            description = "Public. Every vehicle with its status, battery, hub, last telemetry and any fault.")
    @ApiResponse(responseCode = "200", description = "All vehicles")
    public List<VehicleDto> list() {
        return service.listVehicles();
    }
}
