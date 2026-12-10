package pt.ua.coastline.hub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pt.ua.coastline.season.Season;
import pt.ua.coastline.season.SeasonCalendar;
import pt.ua.coastline.vehicle.Vehicle;
import pt.ua.coastline.vehicle.VehicleRepository;
import pt.ua.coastline.vehicle.VehicleStatus;
import pt.ua.coastline.vehicle.VehicleType;
import pt.ua.coastline.zone.Zone;
import pt.ua.coastline.zone.ZoneCap;
import pt.ua.coastline.zone.ZoneCapRepository;
import pt.ua.coastline.zone.ZoneCaps;
import pt.ua.coastline.zone.ZoneRepository;

/**
 * T7 (CL-24): pairwise (combinatorial) test of where a trip may end, BR3 with the seasonal zone caps of BR8.
 *
 * <p>Five parameters decide the outcome of ending a trip at a hub:
 * <ul>
 *   <li>today's season: LOW, MID, HIGH, EVENT (4)</li>
 *   <li>the hub's zone: none, or BEACH, whose caps are the seeded ones: 30, 40, 60, 60 (2)</li>
 *   <li>the vehicle type: E_BIKE, E_SCOOTER, CARGO_BIKE, ADAPTED_BIKE (4)</li>
 *   <li>the hub: has room, or is at its capacity of 10 (2)</li>
 *   <li>vehicles parked in the BEACH zone: 29, 35, 45, 60, chosen around the caps (4)</li>
 * </ul>
 * All combinations are 4 x 2 x 4 x 2 x 4 = 256 cases. The 16 rows below cover every pair of values of any two
 * parameters at least once (docs/qa-manual/pairwise/check_end_trip_pairs.py checks it), and every season with
 * every zone occupancy, the pair that decides the zone cap. The expected outcome of each row is written out from
 * the rules, not computed by the test: a full hub refuses first (HUB_FULL), then a zone at today's cap (ZONE_FULL),
 * else the vehicle is parked at the hub. The vehicle type must not change the outcome.
 */
@ExtendWith(MockitoExtension.class)
class EndTripPairwiseTest {

    private static final double LAT = 40.6405;
    private static final double LON = -8.6538;
    private static final int HUB_CAPACITY = 10;

    @Mock
    private HubRepository hubs;

    @Mock
    private VehicleRepository vehicles;

    @Mock
    private ZoneRepository zones;

    @Mock
    private SeasonCalendar calendar;

    @Mock
    private ZoneCapRepository caps;

    private HubParkingService service;

    @BeforeEach
    void setUp() {
        // the real ZoneCaps, so the season really picks the cap, as in V16__create_zone_and_zone_caps.sql
        service = new HubParkingService(hubs, vehicles, zones, new ZoneCaps(calendar, caps));
        lenient().when(zones.findByCodeForUpdate("BEACH")).thenReturn(Optional.of(new Zone("BEACH", "Beach")));
        for (var cap : List.of(new ZoneCap("BEACH", Season.LOW, 30), new ZoneCap("BEACH", Season.MID, 40),
                new ZoneCap("BEACH", Season.HIGH, 60), new ZoneCap("BEACH", Season.EVENT, 60))) {
            lenient().when(caps.findByKeyZoneCodeAndKeySeason("BEACH", cap.getSeason()))
                    .thenReturn(Optional.of(cap));
        }
    }

    @ParameterizedTest(name = "[{index}] {0} season, zone {1}, {2}, hub {3}, {4} in the zone -> {5}")
    @CsvSource(textBlock = """
            # season, zone,  vehicle type, hub,  parked in zone, expected
            LOW,   NONE,  E_BIKE,       FULL, 29, HUB_FULL
            LOW,   BEACH, E_SCOOTER,    ROOM, 35, ZONE_FULL
            LOW,   BEACH, CARGO_BIKE,   ROOM, 45, ZONE_FULL
            LOW,   NONE,  ADAPTED_BIKE, ROOM, 60, PARKED
            MID,   NONE,  E_SCOOTER,    ROOM, 29, PARKED
            MID,   NONE,  CARGO_BIKE,   FULL, 35, HUB_FULL
            MID,   BEACH, ADAPTED_BIKE, ROOM, 45, ZONE_FULL
            MID,   BEACH, E_BIKE,       ROOM, 60, ZONE_FULL
            HIGH,  BEACH, CARGO_BIKE,   ROOM, 29, PARKED
            HIGH,  NONE,  ADAPTED_BIKE, ROOM, 35, PARKED
            HIGH,  NONE,  E_BIKE,       FULL, 45, HUB_FULL
            HIGH,  BEACH, E_SCOOTER,    FULL, 60, HUB_FULL
            EVENT, BEACH, ADAPTED_BIKE, FULL, 29, HUB_FULL
            EVENT, NONE,  E_BIKE,       ROOM, 35, PARKED
            EVENT, BEACH, E_SCOOTER,    ROOM, 45, PARKED
            EVENT, BEACH, CARGO_BIKE,   ROOM, 60, ZONE_FULL
            """)
    void endingATripFollowsTheHubAndTheSeasonalZoneCapBR3BR8(Season season, String zone, VehicleType type,
            String hubState, long parkedInZone, String expected) {
        String zoneCode = "BEACH".equals(zone) ? "BEACH" : null;
        Hub hub = new Hub("HUB-T7", "Pairwise hub", LAT, LON, HUB_CAPACITY, zoneCode);
        lenient().when(calendar.currentSeason()).thenReturn(season);
        lenient().when(hubs.findAllByOrderByCodeAsc()).thenReturn(List.of(hub));
        lenient().when(hubs.findByCodeForUpdate("HUB-T7")).thenReturn(Optional.of(hub));
        lenient().when(vehicles.countByHubCodeAndStatusNot("HUB-T7", VehicleStatus.IN_USE))
                .thenReturn("FULL".equals(hubState) ? (long) HUB_CAPACITY : HUB_CAPACITY - 1L);
        lenient().when(vehicles.countInZoneWithStatusNot("BEACH", VehicleStatus.IN_USE)).thenReturn(parkedInZone);

        Vehicle vehicle = new Vehicle("T7-001", type, "HUB-ELSEWHERE");
        vehicle.setStatus(VehicleStatus.IN_USE);
        vehicle.setLatitude(LAT);
        vehicle.setLongitude(LON);

        switch (expected) {
            case "PARKED" -> {
                service.park(vehicle);
                assertThat(vehicle.getHubCode()).isEqualTo("HUB-T7");
            }
            case "HUB_FULL" -> assertThatThrownBy(() -> service.park(vehicle))
                    .isExactlyInstanceOf(HubFullException.class);
            case "ZONE_FULL" -> assertThatThrownBy(() -> service.park(vehicle))
                    .isInstanceOf(ZoneFullException.class)
                    .hasMessageContaining(season + " season cap");
            default -> throw new IllegalArgumentException("Unknown outcome " + expected);
        }
        if (!"PARKED".equals(expected)) {
            assertThat(vehicle.getHubCode()).isEqualTo("HUB-ELSEWHERE");
        }
    }
}
