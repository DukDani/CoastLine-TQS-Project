package pt.ua.coastline.vehicle;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/fleet")
@RequiredArgsConstructor
public class FleetStatusController {

    private final FleetStatusService service;

    /** Number of vehicles in each state, per hub. */
    @GetMapping("/status")
    public List<HubFleetStatusDto> status() {
        return service.fleetStatus();
    }
}
