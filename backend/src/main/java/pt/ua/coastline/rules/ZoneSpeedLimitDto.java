package pt.ua.coastline.rules;

/** A zone's speed limit (BR12); {@code ownLimit} is false when the zone follows the limit for other roads. */
public record ZoneSpeedLimitDto(String zoneCode, String zoneName, int speedLimitKmh, boolean ownLimit) {
}
