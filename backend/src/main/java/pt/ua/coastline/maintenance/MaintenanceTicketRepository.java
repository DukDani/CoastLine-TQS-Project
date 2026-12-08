package pt.ua.coastline.maintenance;

import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MaintenanceTicketRepository extends JpaRepository<MaintenanceTicket, Long> {

    List<MaintenanceTicket> findByVehicleCode(String vehicleCode);

    List<MaintenanceTicket> findByTechnicianEmailOrderByDeadlineAtAscIdAsc(String technicianEmail);

    boolean existsByVehicleCodeAndStatus(String vehicleCode, MaintenanceTicketStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from MaintenanceTicket t where t.id = :id")
    Optional<MaintenanceTicket> findByIdForUpdate(@Param("id") long id);

}
