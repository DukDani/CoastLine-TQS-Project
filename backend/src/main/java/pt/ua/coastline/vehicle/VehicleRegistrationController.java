package pt.ua.coastline.vehicle;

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
public class VehicleRegistrationController {

    private final VehicleRegistrationService service;

    /** Registers a vehicle as AVAILABLE. 201 on success, 409 if the code exists, 400 if the hub is unknown or the body invalid. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VehicleDto register(@Valid @RequestBody VehicleRegistrationRequest request) {
        return service.register(request);
    }
}
