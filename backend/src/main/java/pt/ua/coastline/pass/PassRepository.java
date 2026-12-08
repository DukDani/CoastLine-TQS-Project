package pt.ua.coastline.pass;

import jakarta.persistence.LockModeType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PassRepository extends JpaRepository<Pass, Long> {

    List<Pass> findByUserEmailOrderByPurchasedAtDesc(String userEmail);

    /** A tourist's passes, oldest first, locked so two unlocks cannot both use the same single trip. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pass p where p.userEmail = :email order by p.purchasedAt, p.id")
    List<Pass> findByUserEmailForUpdate(@Param("email") String userEmail);
}
