package pt.ua.coastline.rules;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import pt.ua.coastline.zone.Zone;
import pt.ua.coastline.zone.ZoneRepository;

/** US4.2: the maximum trip duration (BR5) and the speed limit of each zone and of other roads (BR12). */
@ExtendWith(MockitoExtension.class)
class TripRulesServiceTest {

    @Mock
    private TripRulesRepository rules;

    @Mock
    private ZoneRepository zones;

    private Zone zone(String code, String name, Integer speedLimitKmh) {
        Zone zone = new Zone(code, name);
        ReflectionTestUtils.setField(zone, "speedLimitKmh", speedLimitKmh);
        return zone;
    }

    private TripRulesService service(TripRules current) {
        when(rules.findById(TripRules.ID)).thenReturn(Optional.ofNullable(current));
        return new TripRulesService(rules, zones);
    }

    @Test
    void aZoneWithItsOwnLimitKeepsItAndOneWithoutFollowsOtherRoadsBR12() {
        when(zones.findAllByOrderByCodeAsc()).thenReturn(List.of(
                zone("BEACH", "Beach", null), zone("OLD-TOWN", "Old town", 10)));

        TripRulesDto dto = service(new TripRules(120, 25)).rules();

        assertThat(dto.maxTripDurationMinutes()).isEqualTo(120);
        assertThat(dto.defaultSpeedLimitKmh()).isEqualTo(25);
        assertThat(dto.zones()).containsExactly(
                new ZoneSpeedLimitDto("BEACH", "Beach", 25, false),
                new ZoneSpeedLimitDto("OLD-TOWN", "Old town", 10, true));
    }

    @Test
    void changingTheRulesAppliesToZonesThatFollowOtherRoadsBR12() {
        TripRules current = new TripRules(120, 25);
        when(zones.findAllByOrderByCodeAsc()).thenReturn(List.of(zone("BEACH", "Beach", null)));

        TripRulesDto dto = service(current).change(new TripRulesRequest(90, 20));

        assertThat(current.getMaxTripMinutes()).isEqualTo(90);
        assertThat(current.getDefaultSpeedLimitKmh()).isEqualTo(20);
        assertThat(dto.zones()).containsExactly(new ZoneSpeedLimitDto("BEACH", "Beach", 20, false));
    }

    @Test
    void theMaximumTripDurationIsReadFromTheRulesBR5() {
        assertThat(service(new TripRules(90, 25)).maxTripMinutes()).isEqualTo(90);
    }

    @Test
    void aMissingRulesRowIsAnError() {
        TripRulesService service = service(null);

        assertThatThrownBy(service::current).isInstanceOf(IllegalStateException.class).hasMessageContaining("V17");
    }
}
