package pt.ua.coastline.dashboard;

import java.util.List;
import pt.ua.coastline.pass.PassDto;

/**
 * US3.4: everything a tourist needs to track what they spend. {@code totalChargedCents} adds up what was charged;
 * a deposit hold is not money spent, so it is left out.
 */
public record TouristDashboardDto(
        DashboardTripDto activeTrip,
        List<DashboardTripDto> pastTrips,
        PassDto currentPass,
        List<PassDto> passes,
        List<ChargeDto> charges,
        long totalChargedCents) {
}
