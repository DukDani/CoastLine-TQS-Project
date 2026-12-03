package pt.ua.coastline.vehicle;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    Optional<Vehicle> findByCode(String code);

    List<Vehicle> findAllByOrderByCodeAsc();

    List<Vehicle> findByStatusAndBatteryLevelGreaterThanEqualOrderByCodeAsc(VehicleStatus status, int minBattery);

    @Modifying
    @Transactional
    @Query(value = """
            INSERT INTO vehicle_status_history (vehicle_code, from_status, to_status, event_kind, changed_at)
            VALUES (:vehicleCode, :fromStatus, :toStatus, :eventKind, :changedAt)
            """, nativeQuery = true)
    void recordStatusChange(
            @Param("vehicleCode") String vehicleCode,
            @Param("fromStatus") String fromStatus,
            @Param("toStatus") String toStatus,
            @Param("eventKind") String eventKind,
            @Param("changedAt") Instant changedAt);
}
