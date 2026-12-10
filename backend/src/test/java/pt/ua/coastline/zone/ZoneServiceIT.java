package pt.ua.coastline.zone;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import pt.ua.coastline.TestcontainersConfiguration;
import pt.ua.coastline.common.TimeConfig;
import pt.ua.coastline.hub.HubZoneService;
import pt.ua.coastline.season.SeasonCalendar;
import pt.ua.coastline.vehicle.VehicleRepository;
import pt.ua.coastline.vehicle.VehicleStatus;

/** US4.1 against PostgreSQL: a zone the manager adds, fills with a hub and re-caps, as the list shows it. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, TimeConfig.class, SeasonCalendar.class, ZoneService.class,
        ZoneCaps.class, HubZoneService.class})
class ZoneServiceIT {

    @Autowired
    private ZoneService service;

    @Autowired
    private HubZoneService hubZones;

    @Autowired
    private ZoneCaps zoneCaps;

    @Autowired
    private VehicleRepository vehicles;

    private ZoneDto marina() {
        return service.list().stream().filter(zone -> zone.code().equals("MARINA")).findFirst().orElseThrow();
    }

    @Test
    void aNewZoneWithAHubCountsTheVehiclesParkedThereAndFollowsItsNewCaps() {
        service.create(new ZoneRequest("MARINA", "Marina", new SeasonCaps(10, 15, 20, 20)));
        assertThat(marina().hubCodes()).isEmpty();
        assertThat(marina().parkedNow()).isZero();

        hubZones.putIntoZone("MARINA", "HUB-PORTO");
        long parkedAtPorto = vehicles.countByHubCodeAndStatusNot("HUB-PORTO", VehicleStatus.IN_USE);
        assertThat(marina().hubCodes()).containsExactly("HUB-PORTO");
        assertThat(marina().parkedNow()).isEqualTo(parkedAtPorto);

        service.change("MARINA", new ZoneChangeRequest("Marina and port", new SeasonCaps(5, 6, 7, 8)));
        assertThat(marina().name()).isEqualTo("Marina and port");
        assertThat(marina().caps()).isEqualTo(new SeasonCaps(5, 6, 7, 8));
        assertThat(zoneCaps.capToday("MARINA").maxVehicles()).isEqualTo(marina().capToday());

        hubZones.takeOutOfZone("MARINA", "HUB-PORTO");
        assertThat(marina().hubCodes()).isEmpty();
    }

    @Test
    void theSeededZonesAreListedWithTheirHubs() {
        assertThat(service.list())
                .extracting(ZoneDto::code, zone -> zone.hubCodes().getFirst())
                .containsExactly(
                        tuple("BEACH", "HUB-PRAIA"),
                        tuple("OLD-TOWN", "HUB-CENTRO"));
    }
}
