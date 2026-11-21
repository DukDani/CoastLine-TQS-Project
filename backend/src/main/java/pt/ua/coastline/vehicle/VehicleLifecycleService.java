package pt.ua.coastline.vehicle;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** US5.2: changes a vehicle's state, allowing only the transitions of business rule BR13. */
@Service
@RequiredArgsConstructor
public class VehicleLifecycleService {

    private final VehicleRepository repository;

    @Transactional
    public VehicleDto changeStatus(String code, VehicleStatus target) {
        Vehicle vehicle = repository.findByCode(code).orElseThrow(() -> new VehicleNotFoundException(code));
        if (!vehicle.getStatus().canTransitionTo(target)) {
            throw new InvalidStatusTransitionException(code, vehicle.getStatus(), target);
        }
        vehicle.setStatus(target);
        return VehicleDto.from(vehicle);
    }
}
