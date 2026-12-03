package pt.ua.coastline.vehicle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pt.ua.coastline.hub.Hub;
import pt.ua.coastline.hub.HubRepository;

@ExtendWith(MockitoExtension.class)
class FleetStatusServiceTest {

    @Mock
    private HubRepository hubs;

    @Mock
    private VehicleRepository vehicles;

    private FleetStatusService service;

    @BeforeEach
    void setUp() {
        service = new FleetStatusService(hubs, vehicles);
    }

    private static Vehicle vehicle(String code, String hub, VehicleStatus status) {
        Vehicle vehicle = new Vehicle(code, VehicleType.E_BIKE, hub);
        vehicle.setStatus(status);
        return vehicle;
    }

    @Test
    void countsTheVehiclesOfEachHubPerState() {
        when(hubs.findAllByOrderByCodeAsc()).thenReturn(List.of(
                new Hub("HUB-A", "A", 40.0, -8.0, 10),
                new Hub("HUB-B", "B", 41.0, -8.5, 5)));
        when(vehicles.findAll()).thenReturn(List.of(
                vehicle("V-1", "HUB-A", VehicleStatus.AVAILABLE),
                vehicle("V-2", "HUB-A", VehicleStatus.AVAILABLE),
                vehicle("V-3", "HUB-A", VehicleStatus.MAINTENANCE)));

        List<HubFleetStatusDto> result = service.fleetStatus();

        assertThat(result).extracting(HubFleetStatusDto::code).containsExactly("HUB-A", "HUB-B");
        HubFleetStatusDto hubA = result.get(0);
        assertThat(hubA.name()).isEqualTo("A");
        assertThat(hubA.capacity()).isEqualTo(10);
        assertThat(hubA.vehicles()).containsEntry(VehicleStatus.AVAILABLE, 2)
                .containsEntry(VehicleStatus.MAINTENANCE, 1)
                .containsEntry(VehicleStatus.IN_USE, 0);
    }

    @Test
    void everyStateIsPresentEvenForAnEmptyHub() {
        when(hubs.findAllByOrderByCodeAsc()).thenReturn(List.of(new Hub("HUB-B", "B", 41.0, -8.5, 5)));
        when(vehicles.findAll()).thenReturn(List.of());

        HubFleetStatusDto hubB = service.fleetStatus().get(0);

        assertThat(hubB.vehicles()).hasSize(VehicleStatus.values().length);
        assertThat(hubB.vehicles().values()).containsOnly(0);
    }

    @Test
    void ignoresVehiclesWithoutAHubOrAtAnUnknownHub() {
        when(hubs.findAllByOrderByCodeAsc()).thenReturn(List.of(new Hub("HUB-A", "A", 40.0, -8.0, 10)));
        when(vehicles.findAll()).thenReturn(List.of(
                vehicle("V-1", null, VehicleStatus.AVAILABLE),
                vehicle("V-2", "HUB-X", VehicleStatus.AVAILABLE)));

        assertThat(service.fleetStatus().get(0).vehicles().values()).containsOnly(0);
    }
}
