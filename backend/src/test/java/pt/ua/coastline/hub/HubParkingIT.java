package pt.ua.coastline.hub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import pt.ua.coastline.TestcontainersConfiguration;
import pt.ua.coastline.common.TimeConfig;
import pt.ua.coastline.season.Season;
import pt.ua.coastline.season.SeasonCalendar;
import pt.ua.coastline.vehicle.Vehicle;
import pt.ua.coastline.vehicle.VehicleRepository;
import pt.ua.coastline.vehicle.VehicleStatus;
import pt.ua.coastline.vehicle.VehicleType;
import pt.ua.coastline.zone.Zone;
import pt.ua.coastline.zone.ZoneCap;
import pt.ua.coastline.zone.ZoneCapRepository;
import pt.ua.coastline.zone.ZoneCaps;
import pt.ua.coastline.zone.ZoneRepository;

/** US3.3 against real PostgreSQL: what a hub and a zone hold (BR3), the nearest hub (BR4) and the row locks. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, TimeConfig.class, SeasonCalendar.class, ZoneCaps.class,
        HubParkingService.class})
class HubParkingIT {

    /** A spot in the Atlantic, far from the seeded hubs. */
    private static final double LAT = 10.0;
    private static final double LON = -30.0;

    @Autowired
    private HubParkingService service;

    @Autowired
    private HubRepository hubs;

    @Autowired
    private VehicleRepository vehicles;

    @Autowired
    private ZoneRepository zones;

    @Autowired
    private ZoneCapRepository caps;

    /** A zone that may hold the given number of vehicles in every season. */
    private void zoneWithCap(String code, int maxVehicles) {
        zones.saveAndFlush(new Zone(code, "Zone " + code));
        for (Season season : Season.values()) {
            caps.save(new ZoneCap(code, season, maxVehicles));
        }
        caps.flush();
    }

    private Vehicle parkedAt(String code, String hubCode, VehicleStatus status) {
        Vehicle vehicle = new Vehicle(code, VehicleType.E_BIKE, hubCode);
        vehicle.setStatus(status);
        return vehicles.save(vehicle);
    }

    private Vehicle arriving(String code) {
        Vehicle vehicle = parkedAt(code, "HUB-IT", VehicleStatus.IN_USE);
        vehicle.setLatitude(LAT);
        vehicle.setLongitude(LON);
        return vehicle;
    }

    @Test
    void occupancyCountsEveryVehicleOfTheHubExceptThoseOnATrip() {
        parkedAt("IT-A1", "HUB-IT", VehicleStatus.AVAILABLE);
        parkedAt("IT-A2", "HUB-IT", VehicleStatus.MAINTENANCE);
        parkedAt("IT-A3", "HUB-IT", VehicleStatus.IN_USE);
        parkedAt("IT-B1", "HUB-OTHER", VehicleStatus.AVAILABLE);

        assertThat(vehicles.countByHubCodeAndStatusNot("HUB-IT", VehicleStatus.IN_USE)).isEqualTo(2);
    }

    @Test
    void theHubRowCanBeLockedForUpdate() {
        hubs.saveAndFlush(new Hub("HUB-IT", "Hub IT", LAT, LON, 2));

        assertThat(hubs.findByCodeForUpdate("HUB-IT")).isPresent();
        assertThat(hubs.findByCodeForUpdate("HUB-NONE")).isEmpty();
    }

    @Test
    void aHubWithSpaceAcceptsTheVehicleAndAssignsItBR3() {
        hubs.saveAndFlush(new Hub("HUB-IT", "Hub IT", LAT, LON, 2));
        parkedAt("IT-A1", "HUB-IT", VehicleStatus.AVAILABLE);
        Vehicle vehicle = arriving("IT-ARR");
        vehicle.setHubCode("HUB-ELSEWHERE");

        service.park(vehicle);

        assertThat(vehicle.getHubCode()).isEqualTo("HUB-IT");
    }

    @Test
    void aFullHubRefusesAndSuggestsAnotherHubWithSpaceBR3() {
        hubs.saveAndFlush(new Hub("HUB-IT", "Hub IT", LAT, LON, 1));
        parkedAt("IT-A1", "HUB-IT", VehicleStatus.AVAILABLE);
        Vehicle vehicle = arriving("IT-ARR");

        assertThatThrownBy(() -> service.park(vehicle))
                .isInstanceOfSatisfying(HubFullException.class, ex -> {
                    assertThat(ex.getSuggestion()).isNotNull();
                    assertThat(ex.getSuggestion().code()).isNotEqualTo("HUB-IT");
                });
    }

    @Test
    void aVehicleFarFromEveryHubIsRefusedBR4() {
        Vehicle vehicle = arriving("IT-ARR");

        assertThatThrownBy(() -> service.park(vehicle)).isInstanceOf(OutsideHubException.class);
    }

    @Test
    void zoneOccupancyCountsEveryHubOfTheZoneExceptVehiclesOnATrip() {
        zoneWithCap("IT-ZONE", 10);
        hubs.save(new Hub("HUB-IT", "Hub IT", LAT, LON, 5, "IT-ZONE"));
        hubs.save(new Hub("HUB-IT-2", "Hub IT 2", LAT + 0.01, LON, 5, "IT-ZONE"));
        hubs.saveAndFlush(new Hub("HUB-OTHER", "Hub other", LAT + 0.02, LON, 5));
        parkedAt("IT-A1", "HUB-IT", VehicleStatus.AVAILABLE);
        parkedAt("IT-A2", "HUB-IT-2", VehicleStatus.MAINTENANCE);
        parkedAt("IT-A3", "HUB-IT-2", VehicleStatus.IN_USE);
        parkedAt("IT-B1", "HUB-OTHER", VehicleStatus.AVAILABLE);

        assertThat(vehicles.countInZoneWithStatusNot("IT-ZONE", VehicleStatus.IN_USE)).isEqualTo(2);
    }

    @Test
    void theZoneRowCanBeLockedForUpdate() {
        zoneWithCap("IT-ZONE", 10);

        assertThat(zones.findByCodeForUpdate("IT-ZONE")).isPresent();
        assertThat(zones.findByCodeForUpdate("IT-NONE")).isEmpty();
    }

    @Test
    void theLastPlaceInAZoneIsAcceptedBR3() {
        zoneWithCap("IT-ZONE", 2);
        hubs.save(new Hub("HUB-IT", "Hub IT", LAT, LON, 5, "IT-ZONE"));
        hubs.saveAndFlush(new Hub("HUB-IT-2", "Hub IT 2", LAT + 0.01, LON, 5, "IT-ZONE"));
        parkedAt("IT-A1", "HUB-IT-2", VehicleStatus.AVAILABLE);
        Vehicle vehicle = arriving("IT-ARR");

        service.park(vehicle);

        assertThat(vehicle.getHubCode()).isEqualTo("HUB-IT");
    }

    @Test
    void aZoneAtItsCapRefusesAlthoughTheHubHasSpaceBR3() {
        zoneWithCap("IT-ZONE", 2);
        hubs.save(new Hub("HUB-IT", "Hub IT", LAT, LON, 5, "IT-ZONE"));
        hubs.saveAndFlush(new Hub("HUB-IT-2", "Hub IT 2", LAT + 0.01, LON, 5, "IT-ZONE"));
        parkedAt("IT-A1", "HUB-IT-2", VehicleStatus.AVAILABLE);
        parkedAt("IT-A2", "HUB-IT-2", VehicleStatus.AVAILABLE);
        Vehicle vehicle = arriving("IT-ARR");

        assertThatThrownBy(() -> service.park(vehicle))
                .isInstanceOfSatisfying(ZoneFullException.class, ex -> {
                    assertThat(ex.getMessage()).contains("cap of 2 vehicles");
                    assertThat(ex.getSuggestion()).isNotNull();
                    assertThat(ex.getSuggestion().code()).isNotIn("HUB-IT", "HUB-IT-2");
                });
    }
}
