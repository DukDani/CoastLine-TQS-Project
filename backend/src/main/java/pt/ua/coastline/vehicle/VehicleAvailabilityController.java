package pt.ua.coastline.vehicle;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/vehicles")
@RequiredArgsConstructor
public class VehicleAvailabilityController {

    private final VehicleAvailabilityService service;

    /** Vehicles a tourist can book now, e.g. {@code GET /api/vehicles/available?hub=HUB-CENTRO&type=E_BIKE}. */
    @GetMapping("/available")
    public List<ReservableVehicleDto> available(
            @RequestParam(name = "hub", required = false) String hub,
            @RequestParam(name = "type", required = false) VehicleType type) {
        return service.findAvailable(hub, type);
    }
}
