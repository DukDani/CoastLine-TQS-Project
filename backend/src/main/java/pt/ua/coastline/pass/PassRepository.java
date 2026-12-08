package pt.ua.coastline.pass;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PassRepository extends JpaRepository<Pass, Long> {

    List<Pass> findByUserEmailOrderByPurchasedAtDesc(String userEmail);
}
