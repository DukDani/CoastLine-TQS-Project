package pt.ua.coastline.rules;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import pt.ua.coastline.TestcontainersConfiguration;

/** US4.2 against PostgreSQL: the seeded rules of scenario S4 and the database's own limits (BR5, BR12). */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, TripRulesService.class})
class TripRulesIT {

    @Autowired
    private TripRulesService service;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TripRulesRepository repository;

    @Test
    void theSeedFollowsScenarioS4() {
        TripRulesDto rules = service.rules();

        assertThat(rules.maxTripDurationMinutes()).isEqualTo(120);
        assertThat(rules.defaultSpeedLimitKmh()).isEqualTo(25);
        assertThat(rules.zones()).contains(
                new ZoneSpeedLimitDto("BEACH", "Beach", 15, true),
                new ZoneSpeedLimitDto("OLD-TOWN", "Old town", 10, true));
    }

    @Test
    void aChangeIsStored() {
        service.change(new TripRulesRequest(90, 20));
        // JPA keeps the change in memory until it flushes; the SQL read below needs it in the table
        repository.flush();

        assertThat(service.maxTripMinutes()).isEqualTo(90);
        assertThat(jdbc.queryForObject("select default_speed_limit_kmh from trip_rules", Integer.class)).isEqualTo(20);
    }

    @Test
    void theDatabaseRefusesASpeedLimitAbove25() {
        assertThatThrownBy(() -> jdbc.update("update zone set speed_limit_kmh = 26 where code = 'BEACH'"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void thereIsOnlyOneRulesRow() {
        assertThatThrownBy(() -> jdbc.update(
                "insert into trip_rules (id, max_trip_minutes, default_speed_limit_kmh) values (2, 120, 25)"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
