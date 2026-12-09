package pt.ua.coastline.season;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import pt.ua.coastline.TestcontainersConfiguration;
import pt.ua.coastline.common.TimeConfig;

/** US4.1 against PostgreSQL: the manager's changes reach the calendar, and BR8 overlaps are refused. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, TimeConfig.class, SeasonCalendar.class, SeasonPeriodService.class})
class SeasonPeriodServiceIT {

    private static final LocalDate JULY_2028 = LocalDate.parse("2028-07-10");

    @Autowired
    private SeasonPeriodService service;

    @Autowired
    private SeasonCalendar calendar;

    private static SeasonPeriodRequest request(Season season, String from, String to, String name) {
        return new SeasonPeriodRequest(season, LocalDate.parse(from), LocalDate.parse(to), name);
    }

    @Test
    void anAddedChangedAndRemovedPeriodDecidesTheSeasonOfItsDays() {
        assertThat(calendar.seasonOn(JULY_2028)).isEqualTo(Season.LOW);

        SeasonPeriodDto summer = service.create(request(Season.HIGH, "2028-06-15", "2028-09-15", "Summer 2028"));
        assertThat(calendar.seasonOn(JULY_2028)).isEqualTo(Season.HIGH);

        service.update(summer.id(), request(Season.MID, "2028-06-15", "2028-09-15", "Mild summer 2028"));
        assertThat(calendar.seasonOn(JULY_2028)).isEqualTo(Season.MID);

        service.delete(summer.id());
        assertThat(calendar.seasonOn(JULY_2028)).isEqualTo(Season.LOW);
    }

    @Test
    void theSeededFestivalCannotBeStretchedOverTheSummer() {
        assertThatThrownBy(() -> service.create(request(Season.EVENT, "2026-08-13", "2026-08-14", "Longer festival")))
                .isInstanceOf(SeasonPeriodOverlapException.class)
                .hasMessageContaining("Summer 2026");
    }

    @Test
    void theListIncludesTheSeededCalendarEarliestFirst() {
        assertThat(service.list())
                .extracting(SeasonPeriodDto::startsOn)
                .isSorted()
                .contains(LocalDate.parse("2026-08-14"));
    }
}
