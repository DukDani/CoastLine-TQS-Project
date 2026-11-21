package pt.ua.coastline.vehicle;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    Optional<Vehicle> findByCode(String code);

    List<Vehicle> findAllByOrderByCodeAsc();

    List<Vehicle> findByStatusAndBatteryLevelGreaterThanEqualOrderByCodeAsc(VehicleStatus status, int minBattery);
}
