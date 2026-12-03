package pt.ua.coastline.vehicle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class VehicleLifecycleServiceTest {

    @Mock
    private VehicleRepository repository;

    private VehicleLifecycleService service;
    private Vehicle vehicle;

    @BeforeEach
    void setUp() {
        service = new VehicleLifecycleService(repository);
        vehicle = new Vehicle("EB-001", VehicleType.E_BIKE, "HUB-CENTRO");
    }

    @Test
    void appliesAValidTransitionAndReturnsTheNewState() {
        when(repository.findByCode("EB-001")).thenReturn(Optional.of(vehicle));

        VehicleDto result = service.changeStatus("EB-001", VehicleStatus.INACTIVE);

        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.INACTIVE);
        assertThat(result.status()).isEqualTo(VehicleStatus.INACTIVE);
    }

    @Test
    void refusesAnInvalidTransitionAndKeepsTheState() {
        vehicle.setStatus(VehicleStatus.IN_USE);
        when(repository.findByCode("EB-001")).thenReturn(Optional.of(vehicle));

        assertThatThrownBy(() -> service.changeStatus("EB-001", VehicleStatus.RETIRED))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessageContaining("IN_USE")
                .hasMessageContaining("RETIRED");
        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.IN_USE);
    }

    @Test
    void refusesToChangeToTheCurrentState() {
        when(repository.findByCode("EB-001")).thenReturn(Optional.of(vehicle));

        assertThatThrownBy(() -> service.changeStatus("EB-001", VehicleStatus.AVAILABLE))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    void refusesBookingTransitionsThatAreValidInTheLifecycle() {
        when(repository.findByCode("EB-001")).thenReturn(Optional.of(vehicle));

        assertThatThrownBy(() -> service.changeStatus("EB-001", VehicleStatus.RESERVED))
                .isInstanceOf(InvalidStatusTransitionException.class);
        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
    }

    @Test
    void unknownVehicleIsNotFound() {
        when(repository.findByCode("EB-404")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.changeStatus("EB-404", VehicleStatus.INACTIVE))
                .isInstanceOf(VehicleNotFoundException.class)
                .hasMessageContaining("EB-404");
    }

    @Test
    void returningAVehicleToAvailableClearsItsResolvedFault() {
        vehicle.setStatus(VehicleStatus.MAINTENANCE);
        vehicle.setFault("BRAKE_FAILURE");
        when(repository.findByCode("EB-001")).thenReturn(Optional.of(vehicle));

        VehicleDto result = service.changeStatus("EB-001", VehicleStatus.AVAILABLE);

        assertThat(result.status()).isEqualTo(VehicleStatus.AVAILABLE);
        assertThat(result.fault()).isNull();
        assertThat(vehicle.getFault()).isNull();
    }
}
