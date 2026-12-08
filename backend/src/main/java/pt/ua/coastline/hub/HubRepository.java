package pt.ua.coastline.hub;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface HubRepository extends JpaRepository<Hub, Long> {

    Optional<Hub> findByCode(String code);

    /** Row lock for ending trips (US3.3): vehicles arriving at one hub are handled one at a time (BR3). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from Hub h where h.code = :code")
    Optional<Hub> findByCodeForUpdate(@Param("code") String code);

    boolean existsByCode(String code);

    List<Hub> findAllByOrderByCodeAsc();
}
