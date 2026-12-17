package pt.ua.coastline.trip;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OvertimeChargeRepository extends JpaRepository<OvertimeCharge, Long> {

    List<OvertimeCharge> findByUserEmailOrderByChargedAtDesc(String userEmail);

    /** Oldest first, the order they are taken from the deposit. */
    List<OvertimeCharge> findByPassIdAndStatusOrderByChargedAtAscIdAsc(Long passId, OvertimeChargeStatus status);
}
