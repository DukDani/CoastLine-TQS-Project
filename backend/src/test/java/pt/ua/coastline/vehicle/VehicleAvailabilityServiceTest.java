package pt.ua.coastline.vehicle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class VehicleAvailabilityServiceTest {

    @Mock
    private VehicleRepository repository;

    private VehicleAvailabilityService service;

    @BeforeEach
    void setUp() {
        service = new VehicleAvailabilityService(repository, 15);
        when(repository.findByStatusAndBatteryLevelGreaterThanEqualOrderByCodeAsc(VehicleStatus.AVAILABLE, 15))
                .thenReturn(List.of(
                        new Vehicle("EB-001", VehicleType.E_BIKE, "HUB-CENTRO"),
                        new Vehicle("ES-001", VehicleType.E_SCOOTER, "HUB-CENTRO"),
                        new Vehicle("EB-003", VehicleType.E_BIKE, "HUB-PRAIA"),
                        vehicleWithFault("EB-004", "HUB-CENTRO")));
    }

    @Test
    void asksTheRepositoryForAvailableVehiclesAtOrAboveTheMinimumBattery() {
        service.findAvailable(null, null);

        verify(repository).findByStatusAndBatteryLevelGreaterThanEqualOrderByCodeAsc(VehicleStatus.AVAILABLE, 15);
    }

    @Test
    void withoutFiltersReturnsEveryAvailableVehicle() {
        assertThat(service.findAvailable(null, null)).extracting(ReservableVehicleDto::code)
                .containsExactly("EB-001", "ES-001", "EB-003");
    }

    @Test
    void filtersByHub() {
        assertThat(service.findAvailable("HUB-PRAIA", null)).extracting(ReservableVehicleDto::code)
                .containsExactly("EB-003");
    }

    @Test
    void filtersByType() {
        assertThat(service.findAvailable(null, VehicleType.E_SCOOTER)).extracting(ReservableVehicleDto::code)
                .containsExactly("ES-001");
    }

    @Test
    void filtersByHubAndType() {
        assertThat(service.findAvailable("HUB-CENTRO", VehicleType.E_BIKE)).extracting(ReservableVehicleDto::code)
                .containsExactly("EB-001");
    }

    @Test
    void blankHubMeansNoHubFilter() {
        assertThat(service.findAvailable(" ", null)).hasSize(3);
    }

    @Test
    void unknownHubGivesAnEmptyList() {
        assertThat(service.findAvailable("HUB-NAO-EXISTE", null)).isEmpty();
    }

    private static Vehicle vehicleWithFault(String code, String hub) {
        Vehicle vehicle = new Vehicle(code, VehicleType.E_BIKE, hub);
        vehicle.setFault("brake sensor fault");
        return vehicle;
    }
}
