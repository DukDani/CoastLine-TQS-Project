package pt.ua.coastline.vehicle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import pt.ua.coastline.hub.HubRepository;

@ExtendWith(MockitoExtension.class)
class VehicleRegistrationServiceTest {

    @Mock
    private VehicleRepository vehicles;

    @Mock
    private HubRepository hubs;

    private VehicleRegistrationService service;

    @BeforeEach
    void setUp() {
        service = new VehicleRegistrationService(vehicles, hubs);
    }

    @Test
    void aNewVehicleStartsAvailable() {
        when(vehicles.findByCode("RG-001")).thenReturn(Optional.empty());
        when(hubs.existsByCode("HUB-CENTRO")).thenReturn(true);
        when(vehicles.saveAndFlush(any(Vehicle.class))).thenAnswer(invocation -> invocation.getArgument(0));

        VehicleDto result = service.register(new VehicleRegistrationRequest("RG-001", VehicleType.E_BIKE, "HUB-CENTRO"));

        assertThat(result.code()).isEqualTo("RG-001");
        assertThat(result.type()).isEqualTo(VehicleType.E_BIKE);
        assertThat(result.hubCode()).isEqualTo("HUB-CENTRO");
        assertThat(result.status()).isEqualTo(VehicleStatus.AVAILABLE);
        assertThat(result.batteryLevel()).isEqualTo(100);
        assertThat(result.locked()).isTrue();
    }

    @Test
    void refusesADuplicateCodeWithoutSaving() {
        when(vehicles.findByCode("EB-001"))
                .thenReturn(Optional.of(new Vehicle("EB-001", VehicleType.E_BIKE, "HUB-CENTRO")));

        assertThatThrownBy(() -> service.register(new VehicleRegistrationRequest("EB-001", VehicleType.E_BIKE, "HUB-CENTRO")))
                .isInstanceOf(DuplicateVehicleException.class)
                .hasMessageContaining("EB-001");
        verify(vehicles, never()).saveAndFlush(any(Vehicle.class));
    }

    @Test
    void refusesAnUnknownHubWithoutSaving() {
        when(vehicles.findByCode("RG-002")).thenReturn(Optional.empty());
        when(hubs.existsByCode("HUB-NAO-EXISTE")).thenReturn(false);

        assertThatThrownBy(() -> service.register(new VehicleRegistrationRequest("RG-002", VehicleType.E_BIKE, "HUB-NAO-EXISTE")))
                .isInstanceOf(UnknownHubException.class)
                .hasMessageContaining("HUB-NAO-EXISTE");
        verify(vehicles, never()).saveAndFlush(any(Vehicle.class));
    }

    @Test
    void aConcurrentDuplicateCaughtByTheDatabaseIsAlsoADuplicate() {
        when(vehicles.findByCode("RG-003")).thenReturn(Optional.empty());
        when(hubs.existsByCode("HUB-CENTRO")).thenReturn(true);
        when(vehicles.saveAndFlush(any(Vehicle.class))).thenThrow(new DataIntegrityViolationException("uk_vehicle_code"));

        assertThatThrownBy(() -> service.register(new VehicleRegistrationRequest("RG-003", VehicleType.E_BIKE, "HUB-CENTRO")))
                .isInstanceOf(DuplicateVehicleException.class)
                .hasMessageContaining("RG-003");
    }
}
