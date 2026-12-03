package pt.ua.coastline.vehicle;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    Optional<Vehicle> findByCode(String code);

    /** Row lock for booking and unlocking (US3.2): requests for one vehicle are handled one at a time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Vehicle v where v.code = :code")
    Optional<Vehicle> findByCodeForUpdate(@Param("code") String code);

    List<Vehicle> findAllByOrderByCodeAsc();

    List<Vehicle> findByStatusAndBatteryLevelGreaterThanEqualOrderByCodeAsc(VehicleStatus status, int minBattery);
}
