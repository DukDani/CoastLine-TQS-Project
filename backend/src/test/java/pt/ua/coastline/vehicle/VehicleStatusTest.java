package pt.ua.coastline.vehicle;

import static org.assertj.core.api.Assertions.assertThat;
import static pt.ua.coastline.vehicle.VehicleStatus.AVAILABLE;
import static pt.ua.coastline.vehicle.VehicleStatus.INACTIVE;
import static pt.ua.coastline.vehicle.VehicleStatus.IN_USE;
import static pt.ua.coastline.vehicle.VehicleStatus.MAINTENANCE;
import static pt.ua.coastline.vehicle.VehicleStatus.RESERVED;
import static pt.ua.coastline.vehicle.VehicleStatus.RETIRED;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** BR13: the transition table of Product Specification 3.3, checked for every pair of states. */
class VehicleStatusTest {

    private static final Map<VehicleStatus, Set<VehicleStatus>> ALLOWED = Map.of(
            AVAILABLE, EnumSet.of(RESERVED, IN_USE, MAINTENANCE, INACTIVE),
            RESERVED, EnumSet.of(IN_USE, AVAILABLE),
            IN_USE, EnumSet.of(AVAILABLE, MAINTENANCE),
            MAINTENANCE, EnumSet.of(AVAILABLE, RETIRED),
            INACTIVE, EnumSet.of(AVAILABLE, RETIRED),
            RETIRED, EnumSet.noneOf(VehicleStatus.class));

    @ParameterizedTest
    @EnumSource(VehicleStatus.class)
    void allowsExactlyTheTransitionsOfTheLifecycle(VehicleStatus from) {
        for (VehicleStatus to : VehicleStatus.values()) {
            assertThat(from.canTransitionTo(to))
                    .as("%s -> %s", from, to)
                    .isEqualTo(ALLOWED.get(from).contains(to));
        }
    }

    @Test
    void retiredIsFinal() {
        for (VehicleStatus to : VehicleStatus.values()) {
            assertThat(RETIRED.canTransitionTo(to)).as("RETIRED -> %s", to).isFalse();
        }
    }

    @Test
    void aVehicleInUseCannotBeRetiredOrDeactivated() {
        assertThat(IN_USE.canTransitionTo(RETIRED)).isFalse();
        assertThat(IN_USE.canTransitionTo(INACTIVE)).isFalse();
    }
}
