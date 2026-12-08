package pt.ua.coastline.pass;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import pt.ua.coastline.season.Season;

public interface PassPriceRepository extends JpaRepository<PassPrice, PassPrice.Key> {

    List<PassPrice> findByKeySeason(Season season);
}
