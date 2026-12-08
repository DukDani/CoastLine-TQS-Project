package pt.ua.coastline.hub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pt.ua.coastline.vehicle.Vehicle;
import pt.ua.coastline.vehicle.VehicleRepository;
import pt.ua.coastline.vehicle.VehicleStatus;
import pt.ua.coastline.vehicle.VehicleType;

@ExtendWith(MockitoExtension.class)
class HubParkingServiceTest {

    private static final double LAT = 40.6405;
    private static final double LON = -8.6538;
    /** Degrees of latitude per metre on the sphere GeoDistance uses. */
    private static final double METRES_PER_DEGREE = 111_194.93;

    @Mock
    private HubRepository hubs;

    @Mock
    private VehicleRepository vehicles;

    private HubParkingService service;

    private final Hub centro = new Hub("HUB-CENTRO", "Centro", LAT, LON, 2);
    private final Hub praia = new Hub("HUB-PRAIA", "Praia", LAT + 500 / METRES_PER_DEGREE, LON, 5);
    private final Hub estacao = new Hub("HUB-ESTACAO", "Estação", LAT + 900 / METRES_PER_DEGREE, LON, 5);

    @BeforeEach
    void setUp() {
        service = new HubParkingService(hubs, vehicles);
    }

    /** An in-use vehicle that is the given number of metres north of the Centro hub, last seen near HUB-ESTACAO. */
    private Vehicle vehicleMetresNorthOfCentro(double metres) {
        Vehicle vehicle = new Vehicle("UB-001", VehicleType.E_BIKE, "HUB-ESTACAO");
        vehicle.setStatus(VehicleStatus.IN_USE);
        vehicle.setLatitude(LAT + metres / METRES_PER_DEGREE);
        vehicle.setLongitude(LON);
        return vehicle;
    }

    private void allHubsExist() {
        when(hubs.findAllByOrderByCodeAsc()).thenReturn(List.of(centro, estacao, praia));
    }

    private void centroIsLockedAndHolds(long held) {
        when(hubs.findByCodeForUpdate("HUB-CENTRO")).thenReturn(Optional.of(centro));
        when(vehicles.countByHubCodeAndStatusNot("HUB-CENTRO", VehicleStatus.IN_USE)).thenReturn(held);
    }

    // ---- BR4: within 30 m of a hub

    @Test
    void aVehicleWithin30MetresIsParkedAtThatHubBR4() {
        allHubsExist();
        centroIsLockedAndHolds(1);
        Vehicle vehicle = vehicleMetresNorthOfCentro(29);

        service.park(vehicle);

        assertThat(vehicle.getHubCode()).isEqualTo("HUB-CENTRO");
    }

    @Test
    void aVehicleMoreThan30MetresFromEveryHubIsRefusedBR4() {
        allHubsExist();
        Vehicle vehicle = vehicleMetresNorthOfCentro(31);

        assertThatThrownBy(() -> service.park(vehicle))
                .isInstanceOf(OutsideHubException.class)
                .hasMessageContaining("UB-001");
        assertThat(vehicle.getHubCode()).isEqualTo("HUB-ESTACAO");
        verify(hubs, never()).findByCodeForUpdate(any());
    }

    @Test
    void aVehicleWithoutAKnownPositionIsRefusedBR4() {
        Vehicle vehicle = new Vehicle("UB-001", VehicleType.E_BIKE, "HUB-CENTRO");

        assertThatThrownBy(() -> service.park(vehicle))
                .isInstanceOf(OutsideHubException.class)
                .hasMessageContaining("no known position");
        verifyNoInteractions(hubs, vehicles);
    }

    @Test
    void withoutAnyHubNothingIsWithin30Metres() {
        when(hubs.findAllByOrderByCodeAsc()).thenReturn(List.of());

        assertThatThrownBy(() -> service.park(vehicleMetresNorthOfCentro(0))).isInstanceOf(OutsideHubException.class);
    }

    // ---- BR3: the hub must have space

    @Test
    void theLastFreeSpaceIsAcceptedBR3() {
        allHubsExist();
        centroIsLockedAndHolds(1);
        Vehicle vehicle = vehicleMetresNorthOfCentro(5);

        service.park(vehicle);

        assertThat(vehicle.getHubCode()).isEqualTo("HUB-CENTRO");
    }

    @Test
    void aFullHubRefusesAndSuggestsTheNearestHubWithSpaceBR3() {
        allHubsExist();
        centroIsLockedAndHolds(2);
        when(vehicles.countByHubCodeAndStatusNot("HUB-PRAIA", VehicleStatus.IN_USE)).thenReturn(0L);
        Vehicle vehicle = vehicleMetresNorthOfCentro(5);

        assertThatThrownBy(() -> service.park(vehicle))
                .isInstanceOfSatisfying(HubFullException.class, ex -> {
                    assertThat(ex.getSuggestion().code()).isEqualTo("HUB-PRAIA");
                    assertThat(ex.getSuggestion().name()).isEqualTo("Praia");
                    assertThat(ex.getSuggestion().distanceMeters()).isEqualTo(495);
                    assertThat(ex.getMessage()).contains("HUB-CENTRO is full").contains("HUB-PRAIA");
                });
        assertThat(vehicle.getHubCode()).isEqualTo("HUB-ESTACAO");
    }

    @Test
    void theSuggestionSkipsHubsThatAreFullToo() {
        allHubsExist();
        centroIsLockedAndHolds(2);
        when(vehicles.countByHubCodeAndStatusNot("HUB-PRAIA", VehicleStatus.IN_USE)).thenReturn(5L);
        when(vehicles.countByHubCodeAndStatusNot("HUB-ESTACAO", VehicleStatus.IN_USE)).thenReturn(1L);

        assertThatThrownBy(() -> service.park(vehicleMetresNorthOfCentro(5)))
                .isInstanceOfSatisfying(HubFullException.class,
                        ex -> assertThat(ex.getSuggestion().code()).isEqualTo("HUB-ESTACAO"));
    }

    @Test
    void whenEveryHubIsFullThereIsNoSuggestion() {
        allHubsExist();
        centroIsLockedAndHolds(2);
        when(vehicles.countByHubCodeAndStatusNot("HUB-PRAIA", VehicleStatus.IN_USE)).thenReturn(5L);
        when(vehicles.countByHubCodeAndStatusNot("HUB-ESTACAO", VehicleStatus.IN_USE)).thenReturn(5L);

        assertThatThrownBy(() -> service.park(vehicleMetresNorthOfCentro(5)))
                .isInstanceOfSatisfying(HubFullException.class, ex -> {
                    assertThat(ex.getSuggestion()).isNull();
                    assertThat(ex.getMessage()).contains("No other hub has space");
                });
    }
}
