package pt.ua.coastline.vehicle;

import java.time.Instant;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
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
        Vehicle vehicle;
        try {
            // saveAndFlush so the UNIQUE violation surfaces here and not at commit, outside this try
            vehicle = vehicles.saveAndFlush(new Vehicle(request.code(), request.type(), request.hubCode()));
        } catch (DataIntegrityViolationException e) {
            // concurrent request with the same code won the race: same answer as the check above
            throw new DuplicateVehicleException(request.code());
        }
        vehicles.recordStatusChange(vehicle.getCode(), null, vehicle.getStatus().name(), "REGISTERED", Instant.now());
        return VehicleDto.from(vehicle);
    }
}
