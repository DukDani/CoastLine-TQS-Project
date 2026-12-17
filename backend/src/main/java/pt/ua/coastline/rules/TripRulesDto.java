package pt.ua.coastline.rules;

import java.util.List;

/** US4.2: the rules every trip follows: the maximum duration (BR5) and the speed limits (BR12). */
public record TripRulesDto(int maxTripDurationMinutes, int defaultSpeedLimitKmh, List<ZoneSpeedLimitDto> zones) {
}
