package pt.ua.coastline.hub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import pt.ua.coastline.TestcontainersConfiguration;
import pt.ua.coastline.vehicle.Vehicle;
import pt.ua.coastline.vehicle.VehicleRepository;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class HubRepositoryIT {

    @Autowired
    private HubRepository repository;

    @Autowired
    private VehicleRepository vehicles;

    @Test
    void flywaySeedIsLoadedAndOrderedByCode() {
        List<Hub> hubs = repository.findAllByOrderByCodeAsc();

        assertThat(hubs).hasSize(4);
        assertThat(hubs).extracting(Hub::getCode).isSorted();
    }

    @Test
    void everySeededVehicleBelongsToAKnownHub() {
        List<String> hubCodes = repository.findAll().stream().map(Hub::getCode).toList();

        assertThat(vehicles.findAll()).extracting(Vehicle::getHubCode).isSubsetOf(hubCodes);
    }

    @Test
    void findsHubByCode() {
        assertThat(repository.findByCode("HUB-PRAIA"))
                .hasValueSatisfying(hub -> assertThat(hub.getCapacity()).isEqualTo(30));
        assertThat(repository.existsByCode("HUB-NAO-EXISTE")).isFalse();
    }

    @Test
    void persistsANewHub() {
        repository.saveAndFlush(new Hub("HUB-NOVO", "Hub Novo", 40.64, -8.65, 20));

        assertThat(repository.findByCode("HUB-NOVO"))
                .hasValueSatisfying(hub -> {
                    assertThat(hub.getName()).isEqualTo("Hub Novo");
                    assertThat(hub.getLatitude()).isEqualTo(40.64);
                    assertThat(hub.getLongitude()).isEqualTo(-8.65);
                });
    }

    @Test
    void databaseRefusesADuplicateCode() {
        assertThatThrownBy(() -> repository.saveAndFlush(new Hub("HUB-CENTRO", "Outro", 40.0, -8.0, 10)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
