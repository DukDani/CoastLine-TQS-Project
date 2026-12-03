package pt.ua.coastline.telemetry.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.time.Instant;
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
class TelemetryServiceTest {

    private static final Instant T0 = Instant.parse("2026-11-17T10:00:00Z");

    @Mock
    private VehicleRepository repository;

    private TelemetryService service;
    private Vehicle vehicle;

    @BeforeEach
    void setUp() {
        service = new TelemetryService(repository, 15);
        vehicle = new Vehicle("EB-001", VehicleType.E_BIKE, "HUB-CENTRO");
    }

    private static TelemetryReading reading(Instant at, int battery, String hub, String fault) {
        return new TelemetryReading("EB-001", at, battery, true, hub, 40.64, -8.65, fault);
    }

    @Test
    void appliesBatteryLockPositionAndTimestamp() {
        when(repository.findByCode("EB-001")).thenReturn(Optional.of(vehicle));

        service.handle(new TelemetryReading("EB-001", T0, 80, false, "HUB-PRAIA", 40.64, -8.65, null));

        assertThat(vehicle.getBatteryLevel()).isEqualTo(80);
        assertThat(vehicle.isLocked()).isFalse();
        assertThat(vehicle.getHubCode()).isEqualTo("HUB-PRAIA");
        assertThat(vehicle.getLatitude()).isEqualTo(40.64);
        assertThat(vehicle.getLastTelemetryAt()).isEqualTo(T0);
        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
    }

    @Test
    void lowBatteryMakesAvailableVehicleUnbookable() {
        when(repository.findByCode("EB-001")).thenReturn(Optional.of(vehicle));

        service.handle(reading(T0, 14, null, null));

        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.MAINTENANCE);
    }

    @Test
    void batteryExactlyAtThresholdStaysAvailable() {
        when(repository.findByCode("EB-001")).thenReturn(Optional.of(vehicle));

        service.handle(reading(T0, 15, null, null));

        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
    }

    @Test
    void faultMovesVehicleToMaintenance() {
        when(repository.findByCode("EB-001")).thenReturn(Optional.of(vehicle));

        service.handle(reading(T0, 90, null, "BRAKE_FAILURE"));

        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.MAINTENANCE);
    }

    @Test
    void lowBatteryDoesNotInterruptVehicleInUse() {
        vehicle.setStatus(VehicleStatus.IN_USE);
        when(repository.findByCode("EB-001")).thenReturn(Optional.of(vehicle));

        service.handle(reading(T0, 5, null, null));

        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.IN_USE);
        assertThat(vehicle.getBatteryLevel()).isEqualTo(5);
    }

    @Test
    void aFaultOnAnInUseVehicleIsStoredWithoutInterruptingTheTrip() {
        vehicle.setStatus(VehicleStatus.IN_USE);
        when(repository.findByCode("EB-001")).thenReturn(Optional.of(vehicle));

        service.handle(reading(T0, 80, null, "BRAKE_FAILURE"));

        assertThat(vehicle.getStatus()).isEqualTo(VehicleStatus.IN_USE);
        assertThat(vehicle.getFault()).isEqualTo("BRAKE_FAILURE");
    }

    @Test
    void outOfOrderReadingIsIgnored() {
        vehicle.setLastTelemetryAt(T0);
        vehicle.setBatteryLevel(50);
        when(repository.findByCode("EB-001")).thenReturn(Optional.of(vehicle));

        service.handle(reading(T0.minusSeconds(5), 99, null, null));

        assertThat(vehicle.getBatteryLevel()).isEqualTo(50);
        assertThat(vehicle.getLastTelemetryAt()).isEqualTo(T0);
    }

    @Test
    void batteryOutsideRangeIsClamped() {
        when(repository.findByCode("EB-001")).thenReturn(Optional.of(vehicle));

        service.handle(reading(T0, 130, null, null));

        assertThat(vehicle.getBatteryLevel()).isEqualTo(100);
    }

    @Test
    void missingHubKeepsPreviousHub() {
        when(repository.findByCode("EB-001")).thenReturn(Optional.of(vehicle));

        service.handle(reading(T0, 70, null, null));

        assertThat(vehicle.getHubCode()).isEqualTo("HUB-CENTRO");
    }

    @Test
    void unknownVehicleIsIgnored() {
        when(repository.findByCode("EB-001")).thenReturn(Optional.empty());

        service.handle(reading(T0, 70, null, null));

        assertThat(vehicle.getLastTelemetryAt()).isNull();
    }
}
