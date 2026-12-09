package pt.ua.coastline.zone;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import pt.ua.coastline.TestcontainersConfiguration;
import pt.ua.coastline.common.TimeConfig;
import pt.ua.coastline.hub.Hub;
import pt.ua.coastline.hub.HubRepository;
import pt.ua.coastline.season.Season;
import pt.ua.coastline.season.SeasonCalendar;

/** US4.1 against PostgreSQL: the seeded zones and caps of scenario S4, and what the database refuses. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, TimeConfig.class, SeasonCalendar.class, ZoneCaps.class})
class ZoneRepositoryIT {

    @Autowired
    private ZoneRepository zones;

    @Autowired
    private ZoneCapRepository caps;

    @Autowired
    private ZoneCaps zoneCaps;

    @Autowired
    private HubRepository hubs;

    @Test
    void theSeededBeachZoneHasThirtyInLowSeasonAndSixtyInHighSeason() {
        assertThat(zoneCaps.capOn("BEACH", LocalDate.parse("2026-01-10")).maxVehicles()).isEqualTo(30);
        assertThat(zoneCaps.capOn("BEACH", LocalDate.parse("2026-07-10")).maxVehicles()).isEqualTo(60);
        assertThat(zoneCaps.capOn("OLD-TOWN", LocalDate.parse("2026-07-10")).maxVehicles()).isEqualTo(25);
    }

    @Test
    void everySeededZoneHasACapForEverySeason() {
        assertThat(zones.findAllByOrderByCodeAsc()).extracting(Zone::getCode).containsExactly("BEACH", "OLD-TOWN");
        zones.findAll().forEach(zone -> assertThat(caps.findByKeyZoneCode(zone.getCode()))
                .extracting(ZoneCap::getSeason)
                .containsExactlyInAnyOrder(Season.values()));
    }

    @Test
    void theSeededHubsAreInTheirZonesAndTheOthersInNone() {
        assertThat(hubs.findByCode("HUB-PRAIA")).map(Hub::getZoneCode).hasValue("BEACH");
        assertThat(hubs.findByCode("HUB-CENTRO")).map(Hub::getZoneCode).hasValue("OLD-TOWN");
        assertThat(hubs.findByCode("HUB-ESTACAO")).hasValueSatisfying(hub -> assertThat(hub.getZoneCode()).isNull());
    }

    @Test
    void theDatabaseRefusesACapForAnUnknownZone() {
        assertThatThrownBy(() -> caps.saveAndFlush(new ZoneCap("NO-SUCH-ZONE", Season.LOW, 10)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void theDatabaseRefusesACapBelowOne() {
        zones.saveAndFlush(new Zone("MARINA", "Marina"));

        assertThatThrownBy(() -> caps.saveAndFlush(new ZoneCap("MARINA", Season.LOW, 0)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void theDatabaseRefusesAHubInAnUnknownZone() {
        Hub nowhere = new Hub("HUB-NOWHERE", "Nowhere", 40.6, -8.6, 10, "NO-SUCH-ZONE");

        assertThatThrownBy(() -> hubs.saveAndFlush(nowhere)).isInstanceOf(DataIntegrityViolationException.class);
    }
}
