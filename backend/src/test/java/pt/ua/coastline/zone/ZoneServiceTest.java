package pt.ua.coastline.zone;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import pt.ua.coastline.season.Season;
import pt.ua.coastline.season.SeasonCalendar;
import pt.ua.coastline.vehicle.VehicleRepository;
import pt.ua.coastline.vehicle.VehicleStatus;

/** US4.1: zones and their cap in every season (BR3), as the municipality manager edits them. */
@ExtendWith(MockitoExtension.class)
class ZoneServiceTest {

    private static final SeasonCaps S4_BEACH = new SeasonCaps(30, 40, 60, 60);

    @Mock
    private ZoneRepository zones;

    @Mock
    private ZoneCapRepository caps;

    @Mock
    private SeasonCalendar calendar;

    @Mock
    private VehicleRepository vehicles;

    @InjectMocks
    private ZoneService service;

    private final List<ZoneCap> beachCaps = new ArrayList<>();

    @BeforeEach
    void beachCapsAreStored() {
        for (Season season : Season.values()) {
            beachCaps.add(new ZoneCap("BEACH", season, S4_BEACH.of(season)));
        }
    }

    private void todayIsHighSeasonAndTheBeachHolds(long parked) {
        when(calendar.currentSeason()).thenReturn(Season.HIGH);
        when(caps.findByKeyZoneCode("BEACH")).thenReturn(beachCaps);
        when(vehicles.countInZoneWithStatusNot("BEACH", VehicleStatus.IN_USE)).thenReturn(parked);
        when(zones.findHubCodes("BEACH")).thenReturn(List.of("HUB-PRAIA"));
    }

    @Test
    void theListShowsEachZonesCapsTodaysCapWhatIsParkedAndItsHubs() {
        when(zones.findAllByOrderByCodeAsc()).thenReturn(List.of(new Zone("BEACH", "Beach")));
        todayIsHighSeasonAndTheBeachHolds(45);

        assertThat(service.list()).containsExactly(
                new ZoneDto("BEACH", "Beach", S4_BEACH, Season.HIGH, 60, 45, List.of("HUB-PRAIA")));
    }

    @Test
    void aNewZoneGetsACapForEverySeason() {
        when(zones.existsByCode("BEACH")).thenReturn(false);
        when(zones.saveAndFlush(any(Zone.class))).thenAnswer(call -> call.getArgument(0));
        todayIsHighSeasonAndTheBeachHolds(0);

        ZoneDto created = service.create(new ZoneRequest("BEACH", "Beach", S4_BEACH));

        ArgumentCaptor<ZoneCap> saved = ArgumentCaptor.forClass(ZoneCap.class);
        verify(caps, times(4)).save(saved.capture());
        assertThat(saved.getAllValues())
                .extracting(ZoneCap::getSeason, ZoneCap::getMaxVehicles)
                .containsExactly(
                        tuple(Season.LOW, 30),
                        tuple(Season.MID, 40),
                        tuple(Season.HIGH, 60),
                        tuple(Season.EVENT, 60));
        assertThat(created.capToday()).isEqualTo(60);
    }

    @Test
    void aZoneCodeCanBeUsedOnlyOnce() {
        when(zones.existsByCode("BEACH")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new ZoneRequest("BEACH", "Beach", S4_BEACH)))
                .isInstanceOf(DuplicateZoneException.class)
                .hasMessageContaining("BEACH");
        verify(zones, never()).saveAndFlush(any());
    }

    @Test
    void whenAConcurrentRequestTakesTheCodeFirstItIsStillADuplicate() {
        when(zones.existsByCode("BEACH")).thenReturn(false);
        when(zones.saveAndFlush(any(Zone.class))).thenThrow(new DataIntegrityViolationException("unique"));

        assertThatThrownBy(() -> service.create(new ZoneRequest("BEACH", "Beach", S4_BEACH)))
                .isInstanceOf(DuplicateZoneException.class);
        verify(caps, never()).save(any());
    }

    @Test
    void changingAZoneRenamesItAndReplacesEveryCap() {
        Zone beach = new Zone("BEACH", "Beach");
        when(zones.findByCode("BEACH")).thenReturn(Optional.of(beach));
        todayIsHighSeasonAndTheBeachHolds(45);

        ZoneDto changed = service.change("BEACH", new ZoneChangeRequest("Beach front", new SeasonCaps(20, 30, 50, 70)));

        assertThat(beach.getName()).isEqualTo("Beach front");
        assertThat(changed.caps()).isEqualTo(new SeasonCaps(20, 30, 50, 70));
        assertThat(changed.capToday()).isEqualTo(50);
    }

    @Test
    void changingAZoneAddsACapThatWasMissing() {
        when(zones.findByCode("BEACH")).thenReturn(Optional.of(new Zone("BEACH", "Beach")));
        beachCaps.removeIf(cap -> cap.getSeason() == Season.EVENT);
        todayIsHighSeasonAndTheBeachHolds(0);

        service.change("BEACH", new ZoneChangeRequest("Beach", S4_BEACH));

        ArgumentCaptor<ZoneCap> saved = ArgumentCaptor.forClass(ZoneCap.class);
        verify(caps).save(saved.capture());
        assertThat(saved.getValue().getSeason()).isEqualTo(Season.EVENT);
        assertThat(saved.getValue().getMaxVehicles()).isEqualTo(60);
    }

    @Test
    void changingAMissingZoneIsNotFound() {
        when(zones.findByCode("NOWHERE")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.change("NOWHERE", new ZoneChangeRequest("X", S4_BEACH)))
                .isInstanceOf(ZoneNotFoundException.class);
    }

    @Test
    void aZoneGetsItsOwnSpeedLimitOrFollowsOtherRoadsAgainBR12() {
        Zone beach = new Zone("BEACH", "Beach");
        when(zones.findByCode("BEACH")).thenReturn(Optional.of(beach));

        service.changeSpeedLimit("BEACH", 15);
        assertThat(beach.getSpeedLimitKmh()).isEqualTo(15);

        service.changeSpeedLimit("BEACH", null);
        assertThat(beach.getSpeedLimitKmh()).isNull();
    }

    @Test
    void theSpeedLimitOfAnUnknownZoneCannotBeSet() {
        when(zones.findByCode("NOWHERE")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.changeSpeedLimit("NOWHERE", 15)).isInstanceOf(ZoneNotFoundException.class);
    }
}
