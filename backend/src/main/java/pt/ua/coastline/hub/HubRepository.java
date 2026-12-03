package pt.ua.coastline.hub;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HubRepository extends JpaRepository<Hub, Long> {

    Optional<Hub> findByCode(String code);

    boolean existsByCode(String code);

    List<Hub> findAllByOrderByCodeAsc();
}
