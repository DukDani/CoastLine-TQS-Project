package pt.ua.coastline.zone;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import pt.ua.coastline.season.Season;

public interface ZoneCapRepository extends JpaRepository<ZoneCap, ZoneCap.Key> {

    Optional<ZoneCap> findByKeyZoneCodeAndKeySeason(String zoneCode, Season season);

    List<ZoneCap> findByKeyZoneCode(String zoneCode);
}
