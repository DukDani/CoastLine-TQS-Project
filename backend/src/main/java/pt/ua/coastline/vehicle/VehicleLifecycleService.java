package pt.ua.coastline.vehicle;

import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * US5.2: changes a vehicle's state on behalf of an operator. Only BR13 transitions are allowed, and not the
 * booking and trip ones (reserve, unlock, end trip), which belong to US3.2 and US3.3.
 */
@Service
@RequiredArgsConstructor
public class VehicleLifecycleService {

    private final VehicleRepository repository;

    @Transactional
    public VehicleDto changeStatus(String code, VehicleStatus target) {
        Vehicle vehicle = repository.findByCode(code).orElseThrow(() -> new VehicleNotFoundException(code));
        if (!vehicle.getStatus().canOperatorTransitionTo(target)) {
            throw new InvalidStatusTransitionException(code, vehicle.getStatus(), target);
        }
        VehicleStatus previous = vehicle.getStatus();
        vehicle.setStatus(target);
        if (previous == VehicleStatus.MAINTENANCE && target == VehicleStatus.AVAILABLE) {
            vehicle.setFault(null);
        }
        repository.recordStatusChange(code, previous.name(), target.name(), "TRANSITION", Instant.now());
        return VehicleDto.from(vehicle);
    }
}
