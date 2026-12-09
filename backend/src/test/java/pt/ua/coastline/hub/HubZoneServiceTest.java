package pt.ua.coastline.hub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pt.ua.coastline.zone.ZoneNotFoundException;
import pt.ua.coastline.zone.ZoneRepository;

/** US4.1: the manager chooses which hubs a zone's seasonal cap applies to (BR3). */
@ExtendWith(MockitoExtension.class)
class HubZoneServiceTest {

    @Mock
    private HubRepository hubs;

    @Mock
    private ZoneRepository zones;

    @InjectMocks
    private HubZoneService service;

    private final Hub porto = new Hub("HUB-PORTO", "Porto", 40.66, -8.72, 15);

    @Test
    void aHubPutIntoAZoneIsInIt() {
        when(zones.existsByCode("BEACH")).thenReturn(true);
        when(hubs.findByCode("HUB-PORTO")).thenReturn(Optional.of(porto));

        HubDto moved = service.putIntoZone("BEACH", "HUB-PORTO");

        assertThat(moved.zoneCode()).isEqualTo("BEACH");
        assertThat(porto.getZoneCode()).isEqualTo("BEACH");
    }

    @Test
    void puttingAHubIntoAnotherZoneMovesIt() {
        Hub praia = new Hub("HUB-PRAIA", "Praia", 40.62, -8.75, 30, "BEACH");
        when(zones.existsByCode("OLD-TOWN")).thenReturn(true);
        when(hubs.findByCode("HUB-PRAIA")).thenReturn(Optional.of(praia));

        service.putIntoZone("OLD-TOWN", "HUB-PRAIA");

        assertThat(praia.getZoneCode()).isEqualTo("OLD-TOWN");
    }

    @Test
    void anUnknownZoneIsNotFoundAndNoHubIsTouched() {
        when(zones.existsByCode("NOWHERE")).thenReturn(false);

        assertThatThrownBy(() -> service.putIntoZone("NOWHERE", "HUB-PORTO")).isInstanceOf(ZoneNotFoundException.class);
        verifyNoInteractions(hubs);
    }

    @Test
    void anUnknownHubIsNotFound() {
        when(zones.existsByCode("BEACH")).thenReturn(true);
        when(hubs.findByCode("HUB-NONE")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.putIntoZone("BEACH", "HUB-NONE")).isInstanceOf(HubNotFoundException.class);
        assertThatThrownBy(() -> service.takeOutOfZone("BEACH", "HUB-NONE")).isInstanceOf(HubNotFoundException.class);
    }

    @Test
    void aHubTakenOutOfItsZoneIsInNone() {
        Hub praia = new Hub("HUB-PRAIA", "Praia", 40.62, -8.75, 30, "BEACH");
        when(hubs.findByCode("HUB-PRAIA")).thenReturn(Optional.of(praia));

        service.takeOutOfZone("BEACH", "HUB-PRAIA");

        assertThat(praia.getZoneCode()).isNull();
    }

    @Test
    void takingAHubOutOfAZoneItIsNotInIsRefused() {
        Hub praia = new Hub("HUB-PRAIA", "Praia", 40.62, -8.75, 30, "BEACH");
        when(hubs.findByCode("HUB-PRAIA")).thenReturn(Optional.of(praia));

        assertThatThrownBy(() -> service.takeOutOfZone("OLD-TOWN", "HUB-PRAIA"))
                .isInstanceOf(HubNotInZoneException.class)
                .hasMessage("Hub HUB-PRAIA is not in zone OLD-TOWN");
        assertThat(praia.getZoneCode()).isEqualTo("BEACH");
    }
}
