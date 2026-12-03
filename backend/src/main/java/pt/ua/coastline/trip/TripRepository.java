package pt.ua.coastline.trip;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TripRepository extends JpaRepository<Trip, Long> {

    boolean existsByUserEmailAndEndedAtIsNull(String userEmail);

    List<Trip> findByVehicleCode(String vehicleCode);
}
