package pt.ua.coastline.booking;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    /** Slots overlap when each starts before the other ends, so back-to-back slots (end = next start) do not (BR10). */
    @Query("""
            select count(b) > 0 from Booking b
            where b.vehicleCode = :code and b.status = :status and b.startsAt < :end and b.endsAt > :start""")
    boolean existsOverlapping(
            @Param("code") String vehicleCode,
            @Param("status") BookingStatus status,
            @Param("start") Instant start,
            @Param("end") Instant end);

    boolean existsByVehicleCodeAndStatus(String vehicleCode, BookingStatus status);

    List<Booking> findByVehicleCode(String vehicleCode);

    List<Booking> findByUserEmailOrderByStartsAtDesc(String userEmail);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") Long id);

    /** Bookings that started at or before {@code limit} and were not unlocked, locked so unlocking cannot race expiry. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.status = :status and b.startsAt <= :limit order by b.startsAt")
    List<Booking> findDueForUpdate(@Param("status") BookingStatus status, @Param("limit") Instant limit);
}
