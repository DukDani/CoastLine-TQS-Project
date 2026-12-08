package pt.ua.coastline.season;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** BR8: every date belongs to exactly one season. */
@ExtendWith(MockitoExtension.class)
class SeasonCalendarTest {

    private static final LocalDate DAY = LocalDate.parse("2026-08-15");
    private static final ZoneId LISBON = ZoneId.of("Europe/Lisbon");

    @Mock
    private SeasonPeriodRepository periods;

    private SeasonCalendar calendar(Clock clock) {
        return new SeasonCalendar(periods, clock);
    }

    private static SeasonPeriod period(Season season) {
        return new SeasonPeriod(season, DAY.minusDays(1), DAY.plusDays(1), season.name());
    }

    @Test
    void aDateOutsideEveryPeriodIsLowSeason() {
        when(periods.findCovering(DAY)).thenReturn(List.of());

        assertThat(calendar(Clock.systemUTC()).seasonOn(DAY)).isEqualTo(Season.LOW);
    }

    @Test
    void aDateInsideOnePeriodHasThatPeriodsSeason() {
        when(periods.findCovering(DAY)).thenReturn(List.of(period(Season.HIGH)));

        assertThat(calendar(Clock.systemUTC()).seasonOn(DAY)).isEqualTo(Season.HIGH);
    }

    @Test
    void anEventInsideHighSeasonMakesTheDateAnEventDay() {
        when(periods.findCovering(DAY)).thenReturn(List.of(period(Season.EVENT), period(Season.HIGH)));

        assertThat(calendar(Clock.systemUTC()).seasonOn(DAY)).isEqualTo(Season.EVENT);
    }

    @Test
    void overlappingPeriodsGiveOneSeasonWhateverTheirOrder() {
        when(periods.findCovering(DAY)).thenReturn(List.of(period(Season.MID), period(Season.HIGH), period(Season.LOW)));

        assertThat(calendar(Clock.systemUTC()).seasonOn(DAY)).isEqualTo(Season.HIGH);
    }

    @Test
    void todayIsTheDateInTheTownNotInUtc() {
        // 23:30 UTC on 14 August is already 00:30 on 15 August in Lisbon (summer time)
        Clock lateEvening = Clock.fixed(Instant.parse("2026-08-14T23:30:00Z"), LISBON);
        when(periods.findCovering(DAY)).thenReturn(List.of(period(Season.EVENT)));

        assertThat(calendar(lateEvening).currentSeason()).isEqualTo(Season.EVENT);
    }
}
