package pt.ua.coastline.vehicle;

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
public class VehicleLifecycleController {

    private final VehicleLifecycleService service;

    /** Operator action. 404 if the vehicle does not exist, 409 if the transition is not allowed (BR13, booking and trip transitions excluded). */
    @PutMapping("/{code}/status")
    public VehicleDto changeStatus(
            @PathVariable("code") String code,
            @Valid @RequestBody StatusChangeRequest request) {
        return service.changeStatus(code, request.status());
    }
}
