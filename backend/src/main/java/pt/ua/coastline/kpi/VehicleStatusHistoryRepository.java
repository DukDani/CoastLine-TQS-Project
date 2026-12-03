package pt.ua.coastline.kpi;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VehicleStatusHistoryRepository extends JpaRepository<VehicleStatusHistory, Long> {

    List<VehicleStatusHistory> findByChangedAtLessThanOrderByVehicleCodeAscChangedAtAsc(Instant endExclusive);
}
