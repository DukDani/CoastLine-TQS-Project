package pt.ua.coastline.maintenance;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class MaintenanceSlaPolicyTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-07-01T10:00:00Z"), ZoneId.of("Europe/Lisbon"));
    private final MaintenanceSlaPolicy policy = new MaintenanceSlaPolicy(
            new SystemMaintenanceClock(CLOCK), "--06-15", "--09-15");

    @Test
    void highSeasonIncludesBothConfiguredBoundaryDatesBR14() {
        assertThat(policy.seasonAt(Instant.parse("2026-06-14T23:00:00Z"))).isEqualTo(MaintenanceSlaSeason.HIGH);
        assertThat(policy.seasonAt(Instant.parse("2026-06-14T10:00:00Z"))).isEqualTo(MaintenanceSlaSeason.OTHER);
        assertThat(policy.seasonAt(Instant.parse("2026-09-15T22:59:00Z"))).isEqualTo(MaintenanceSlaSeason.HIGH);
        assertThat(policy.seasonAt(Instant.parse("2026-09-15T23:00:00Z"))).isEqualTo(MaintenanceSlaSeason.OTHER);
    }

    @Test
    void assignsFourHoursInHighSeasonAndTwentyFourOtherwiseBR14() {
        assertThat(policy.hoursFor(MaintenanceSlaSeason.HIGH)).isEqualTo(4);
        assertThat(policy.hoursFor(MaintenanceSlaSeason.OTHER)).isEqualTo(24);
    }

    @Test
    void supportsAHighSeasonThatCrossesTheEndOfTheYear() {
        MaintenanceSlaPolicy yearEndPolicy = new MaintenanceSlaPolicy(
                new SystemMaintenanceClock(CLOCK), "--11-01", "--02-28");

        assertThat(yearEndPolicy.seasonAt(Instant.parse("2026-12-01T10:00:00Z")))
                .isEqualTo(MaintenanceSlaSeason.HIGH);
        assertThat(yearEndPolicy.seasonAt(Instant.parse("2026-01-15T10:00:00Z")))
                .isEqualTo(MaintenanceSlaSeason.HIGH);
        assertThat(yearEndPolicy.seasonAt(Instant.parse("2026-07-01T10:00:00Z")))
                .isEqualTo(MaintenanceSlaSeason.OTHER);
        assertThat(yearEndPolicy.seasonAt(Instant.parse("2026-04-01T10:00:00Z")))
                .isEqualTo(MaintenanceSlaSeason.OTHER);
    }

    @Test
    void supportsAHighSeasonContainingOneCalendarDay() {
        MaintenanceSlaPolicy oneDayPolicy = new MaintenanceSlaPolicy(
                new SystemMaintenanceClock(CLOCK), "--07-01", "--07-01");

        assertThat(oneDayPolicy.seasonAt(Instant.parse("2026-07-01T10:00:00Z")))
                .isEqualTo(MaintenanceSlaSeason.HIGH);
        assertThat(oneDayPolicy.seasonAt(Instant.parse("2026-07-02T10:00:00Z")))
                .isEqualTo(MaintenanceSlaSeason.OTHER);
    }
}
