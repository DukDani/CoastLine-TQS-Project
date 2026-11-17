package pt.ua.coastline.vehicle;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import pt.ua.coastline.TestcontainersConfiguration;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class VehicleRepositoryIT {

    @Autowired
    private VehicleRepository repository;

    @Test
    void flywaySeedIsLoadedAndOrderedByCode() {
        List<Vehicle> vehicles = repository.findAllByOrderByCodeAsc();

        assertThat(vehicles).hasSize(10);
        assertThat(vehicles).extracting(Vehicle::getCode).isSorted();
    }

    @Test
    void findsVehicleByCode() {
        assertThat(repository.findByCode("CB-001"))
                .hasValueSatisfying(v -> assertThat(v.getType()).isEqualTo(VehicleType.CARGO_BIKE));
        assertThat(repository.findByCode("XX-999")).isEmpty();
    }

    @Test
    void persistsNewVehicle() {
        repository.saveAndFlush(new Vehicle("EB-099", VehicleType.E_BIKE, "HUB-PRAIA"));

        assertThat(repository.findByCode("EB-099"))
                .hasValueSatisfying(v -> {
                    assertThat(v.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
                    assertThat(v.getBatteryLevel()).isEqualTo(100);
                });
    }
}
