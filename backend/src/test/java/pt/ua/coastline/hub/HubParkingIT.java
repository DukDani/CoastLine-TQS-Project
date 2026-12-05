package pt.ua.coastline.hub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import pt.ua.coastline.TestcontainersConfiguration;
import pt.ua.coastline.vehicle.Vehicle;
import pt.ua.coastline.vehicle.VehicleRepository;
import pt.ua.coastline.vehicle.VehicleStatus;
import pt.ua.coastline.vehicle.VehicleType;

/** US3.3 against real PostgreSQL: what a hub holds (BR3), the nearest hub (BR4) and the row lock query. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, HubParkingService.class})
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
}
