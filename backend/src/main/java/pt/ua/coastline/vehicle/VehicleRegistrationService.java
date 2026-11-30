package pt.ua.coastline.vehicle;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.coastline.hub.HubRepository;

/** US5.1: registers vehicles. The code is unique, the hub must exist and a new vehicle starts as AVAILABLE. */
@Service
@RequiredArgsConstructor
public class VehicleRegistrationService {

    private final VehicleRepository vehicles;
    private final HubRepository hubs;

    @Transactional
    public VehicleDto register(VehicleRegistrationRequest request) {
        if (vehicles.findByCode(request.code()).isPresent()) {
            throw new DuplicateVehicleException(request.code());
        }
        if (!hubs.existsByCode(request.hubCode())) {
            throw new UnknownHubException(request.hubCode());
        }
        Vehicle vehicle = vehicles.save(new Vehicle(request.code(), request.type(), request.hubCode()));
        return VehicleDto.from(vehicle);
    }
}
