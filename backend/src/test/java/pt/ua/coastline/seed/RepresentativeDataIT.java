package pt.ua.coastline.seed;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import pt.ua.coastline.TestcontainersConfiguration;
import pt.ua.coastline.common.TimeConfig;
import pt.ua.coastline.kpi.KpiReportDto;
import pt.ua.coastline.kpi.KpiSeason;
import pt.ua.coastline.kpi.KpiService;
import pt.ua.coastline.kpi.TechnicalMetricsService;
import pt.ua.coastline.season.SeasonCalendar;
import pt.ua.coastline.zone.ZoneCaps;

/**
 * CL-21 against PostgreSQL: the representative data of the deployed MVP (db/seed) is the size the iteration asks
 * for, agrees with the business rules and with itself, gives the KPIs something to show, and holds no credential.
 * This context has its own database, so the other integration tests keep the small seed.
 */
@DataJpaTest(properties = "spring.flyway.locations=classpath:db/migration,classpath:db/seed")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, TimeConfig.class, SeasonCalendar.class, ZoneCaps.class, KpiService.class})
class RepresentativeDataIT {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ZoneCaps zoneCaps;

    @Autowired
    private KpiService kpis;

    @Autowired
    private Clock clock;

    @MockitoBean
    private TechnicalMetricsService technicalMetrics;

    @Test
    void theMvpHasTwelveHubsTwoHundredVehiclesAndEveryKindOfRecord() {
        assertThat(count("SELECT count(*) FROM hub")).isEqualTo(12);
        assertThat(count("SELECT count(*) FROM vehicle")).isEqualTo(200);
        assertThat(count("SELECT count(DISTINCT type) FROM vehicle")).isEqualTo(4);
        assertThat(count("SELECT count(*) FROM app_user WHERE role = 'TOURIST'")).isEqualTo(800);
        assertThat(count("SELECT count(DISTINCT role) FROM app_user")).isEqualTo(4);
        assertThat(count("SELECT count(*) FROM trip")).isGreaterThan(10_000);
        assertThat(count("SELECT count(DISTINCT product) FROM pass")).isEqualTo(4);
        assertThat(count("SELECT count(DISTINCT status) FROM booking")).isEqualTo(2);
        assertThat(count("SELECT count(DISTINCT status) FROM maintenance_ticket")).isEqualTo(2);
        assertThat(count("SELECT count(DISTINCT status) FROM vehicle")).isEqualTo(5);
    }

    @Test
    void everyVehicleIsAtAHubAndEveryHubAndZoneStillHasRoom() {
        assertThat(count("SELECT count(*) FROM vehicle v WHERE NOT EXISTS "
                + "(SELECT 1 FROM hub h WHERE h.code = v.hub_code)")).isZero();
        assertThat(count("SELECT count(*) FROM hub h WHERE capacity <= "
                + "(SELECT count(*) FROM vehicle v WHERE v.hub_code = h.code AND v.status <> 'IN_USE')")).isZero();

        // BR3: whatever today's season, a trip can still end in each zone
        LocalDate today = LocalDate.now(clock);
        List<Map<String, Object>> parkedPerZone = jdbc.queryForList(
                "SELECT h.zone_code, count(v.id) AS parked FROM hub h JOIN vehicle v ON v.hub_code = h.code "
                        + "WHERE h.zone_code IS NOT NULL AND v.status <> 'IN_USE' GROUP BY h.zone_code");
        assertThat(parkedPerZone).hasSize(2).allSatisfy(zone -> assertThat(((Number) zone.get("parked")).intValue())
                .isLessThan(zoneCaps.capOn((String) zone.get("zone_code"), today).maxVehicles()));
    }

    @Test
    void theStatusHistoryOfEveryVehicleIsAnUnbrokenChainEndingInItsStatus() {
        assertThat(count("SELECT count(*) FROM (SELECT from_status, lag(to_status) OVER "
                + "(PARTITION BY vehicle_code ORDER BY changed_at, id) AS previous FROM vehicle_status_history) h "
                + "WHERE h.from_status IS NOT NULL AND h.from_status IS DISTINCT FROM h.previous")).isZero();
        assertThat(count("SELECT count(*) FROM vehicle v WHERE v.status IS DISTINCT FROM (SELECT h.to_status FROM "
                + "vehicle_status_history h WHERE h.vehicle_code = v.code ORDER BY h.changed_at DESC, h.id DESC "
                + "LIMIT 1)")).isZero();
    }

    @Test
    void tripsNeverOverlapAndEachOneUsedAPassOfItsTourist() {
        for (String sharedColumn : List.of("vehicle_code", "user_email")) {
            assertThat(count("SELECT count(*) FROM trip a JOIN trip b ON a." + sharedColumn + " = b." + sharedColumn
                    + " AND a.id < b.id AND tstzrange(a.started_at, coalesce(a.ended_at, 'infinity')) "
                    + "&& tstzrange(b.started_at, coalesce(b.ended_at, 'infinity'))"))
                    .as("trips sharing a %s overlap", sharedColumn)
                    .isZero();
        }
        assertThat(count("SELECT count(*) FROM trip t LEFT JOIN pass p ON p.id = t.pass_id "
                + "WHERE p.id IS NULL OR p.user_email <> t.user_email OR p.purchased_at > t.started_at "
                + "OR p.started_at > t.started_at OR (p.valid_until IS NOT NULL AND p.valid_until < t.started_at)"))
                .isZero();
        assertThat(count("SELECT count(*) FROM trip t JOIN app_user u ON u.email = t.user_email "
                + "WHERE u.role = 'TOURIST'")).isEqualTo(count("SELECT count(*) FROM trip"));
    }

    @Test
    void todaysTripsBookingsAndTicketsMatchTheVehiclesThatHaveThem() {
        assertThat(codes("SELECT vehicle_code FROM trip WHERE ended_at IS NULL"))
                .containsExactlyInAnyOrderElementsOf(codes("SELECT code FROM vehicle WHERE status = 'IN_USE'"))
                .isNotEmpty();
        assertThat(codes("SELECT vehicle_code FROM booking WHERE status = 'BOOKED' AND starts_at > now()"))
                .containsExactlyInAnyOrderElementsOf(codes("SELECT code FROM vehicle WHERE status = 'RESERVED'"))
                .isNotEmpty();
        assertThat(codes("SELECT vehicle_code FROM maintenance_ticket WHERE status = 'OPEN'"))
                .containsExactlyInAnyOrderElementsOf(codes("SELECT code FROM vehicle WHERE status = 'MAINTENANCE'"))
                .isNotEmpty();
    }

    @Test
    void ticketsFollowTheSeasonalSlaAndSomeMissedIt() {
        assertThat(count("SELECT count(*) FROM maintenance_ticket WHERE sla_hours <> "
                + "CASE sla_season WHEN 'HIGH' THEN 4 ELSE 24 END "
                + "OR deadline_at <> opened_at + make_interval(hours => sla_hours) "
                + "OR (status = 'CLOSED' AND sla_breached <> (closed_at > deadline_at))")).isZero();
        assertThat(count("SELECT count(*) FROM maintenance_ticket WHERE sla_breached")).isPositive();
    }

    @Test
    void theKpisShowMoreTripsADayInHighSeasonThanInLowSeason() {
        KpiReportDto summer = kpis.report(LocalDate.parse("2026-07-01"), LocalDate.parse("2026-07-31"), KpiSeason.HIGH);
        KpiReportDto november = kpis.report(LocalDate.parse("2026-11-01"), LocalDate.parse("2026-11-30"), KpiSeason.LOW);

        assertThat(summer.historyComplete()).isTrue();
        assertThat(summer.tripsPerDay()).isGreaterThan(november.tripsPerDay() * 3);
        assertThat(summer.utilizationPercent()).isGreaterThan(november.utilizationPercent());
        assertThat(summer.availabilityPercent()).isBetween(80.0, 100.0);
        assertThat(summer.averageRepairHours()).isPositive();
    }

    @Test
    void noSeededAccountCanLogInAndAllAreSyntheticAdults() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        List<String> hashes = jdbc.queryForList(
                "SELECT DISTINCT password_hash FROM app_user WHERE email LIKE 'seed.%'", String.class);
        assertThat(hashes).isNotEmpty().allSatisfy(hash -> {
            assertThat(hash).doesNotStartWith("$2");
            assertThat(encoder.matches(hash, hash)).isFalse();
        });
        assertThat(count("SELECT count(*) FROM app_user WHERE email NOT LIKE '%@example.test'")).isZero();
        // BR1: no tourist under 16
        assertThat(count("SELECT count(*) FROM app_user WHERE role = 'TOURIST' "
                + "AND birth_date > current_date - interval '16 years'")).isZero();
    }

    @Test
    void runningTheSeedAgainAddsNothing() throws IOException {
        long trips = count("SELECT count(*) FROM trip");
        long history = count("SELECT count(*) FROM vehicle_status_history");

        jdbc.execute(new ClassPathResource("db/seed/R__seed_representative_data.sql")
                .getContentAsString(StandardCharsets.UTF_8));

        assertThat(count("SELECT count(*) FROM hub")).isEqualTo(12);
        assertThat(count("SELECT count(*) FROM trip")).isEqualTo(trips);
        assertThat(count("SELECT count(*) FROM vehicle_status_history")).isEqualTo(history);
    }

    private long count(String sql) {
        Long value = jdbc.queryForObject(sql, Long.class);
        return value == null ? 0 : value;
    }

    private List<String> codes(String sql) {
        return jdbc.queryForList(sql, String.class);
    }
}
