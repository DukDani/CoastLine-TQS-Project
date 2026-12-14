package pt.ua.coastline.trip;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TripRepository extends JpaRepository<Trip, Long> {

    boolean existsByUserEmailAndEndedAtIsNull(String userEmail);

    boolean existsByPassIdAndEndedAtIsNull(Long passId);

    List<Trip> findByVehicleCode(String vehicleCode);

    List<Trip> findByUserEmailOrderByStartedAtDesc(String userEmail);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Trip t where t.id = :id")
    Optional<Trip> findByIdForUpdate(@Param("id") Long id);
}
