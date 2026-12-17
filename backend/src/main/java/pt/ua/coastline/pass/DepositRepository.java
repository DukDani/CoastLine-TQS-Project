package pt.ua.coastline.pass;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DepositRepository extends JpaRepository<Deposit, Long> {

    boolean existsByPassId(Long passId);

    List<Deposit> findByUserEmailOrderByHeldAtDesc(String userEmail);

    List<Deposit> findByStatus(DepositStatus status);

    /** Locked, so a deposit is settled only once even if two settlements overlap. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Deposit d where d.id = :id")
    Optional<Deposit> findByIdForUpdate(@Param("id") Long id);
}
