package pt.ua.coastline.vehicle;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    Optional<Vehicle> findByCode(String code);

    /** Row lock for booking and unlocking (US3.2): requests for one vehicle are handled one at a time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Vehicle v where v.code = :code")
    Optional<Vehicle> findByCodeForUpdate(@Param("code") String code);

    List<Vehicle> findAllByOrderByCodeAsc();

    /** Vehicles assigned to a hub that are not out on a trip: what the hub holds (BR3). */
    long countByHubCodeAndStatusNot(String hubCode, VehicleStatus status);

    /** Vehicles parked at any hub of the zone, those on a trip excluded (BR3 zone caps, US4.1). */
    @Query("select count(v) from Vehicle v where v.status <> :status"
            + " and v.hubCode in (select h.code from Hub h where h.zoneCode = :zoneCode)")
    long countInZoneWithStatusNot(@Param("zoneCode") String zoneCode, @Param("status") VehicleStatus status);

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
