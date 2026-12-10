package pt.ua.coastline.zone;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ZoneRepository extends JpaRepository<Zone, Long> {

    Optional<Zone> findByCode(String code);

    /** Row lock for ending trips (US3.3): vehicles arriving anywhere in one zone are handled one at a time (BR3). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select z from Zone z where z.code = :code")
    Optional<Zone> findByCodeForUpdate(@Param("code") String code);

    List<Zone> findAllByOrderByCodeAsc();

    boolean existsByCode(String code);

    /** Codes of the hubs in the zone. Hub is named only in the query, so this package does not depend on hub's. */
    @Query("select h.code from Hub h where h.zoneCode = :code order by h.code")
    List<String> findHubCodes(@Param("code") String code);
}
