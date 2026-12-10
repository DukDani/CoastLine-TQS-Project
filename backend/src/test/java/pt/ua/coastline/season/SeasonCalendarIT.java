package pt.ua.coastline.season;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import pt.ua.coastline.TestcontainersConfiguration;
import pt.ua.coastline.common.TimeConfig;
import pt.ua.coastline.pass.PassProduct;
import pt.ua.coastline.pass.PriceList;

/** BR8 against the seeded calendar and prices in PostgreSQL: inclusive boundaries, no overlaps, scenario S1 prices. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, TimeConfig.class, SeasonCalendar.class, PriceList.class})
class SeasonCalendarIT {

    @Autowired
    private SeasonCalendar calendar;

    @Autowired
    private PriceList priceList;

    @Autowired
    private SeasonPeriodRepository periods;

    @Test
    void bothEndsOfAPeriodBelongToIt() {
        periods.save(new SeasonPeriod(Season.HIGH, LocalDate.parse("2030-06-15"), LocalDate.parse("2030-09-15"), "Summer 2030"));

        assertThat(calendar.seasonOn(LocalDate.parse("2030-06-14"))).isEqualTo(Season.LOW);
        assertThat(calendar.seasonOn(LocalDate.parse("2030-06-15"))).isEqualTo(Season.HIGH);
        assertThat(calendar.seasonOn(LocalDate.parse("2030-09-15"))).isEqualTo(Season.HIGH);
        assertThat(calendar.seasonOn(LocalDate.parse("2030-09-16"))).isEqualTo(Season.LOW);
    }

    @Test
    void theSeededSummerStopsForTheFestivalAndResumesAfterIt() {
        assertThat(calendar.seasonOn(LocalDate.parse("2026-01-10"))).isEqualTo(Season.LOW);
        assertThat(calendar.seasonOn(LocalDate.parse("2026-05-10"))).isEqualTo(Season.MID);
        assertThat(calendar.seasonOn(LocalDate.parse("2026-08-13"))).isEqualTo(Season.HIGH);
        assertThat(calendar.seasonOn(LocalDate.parse("2026-08-14"))).isEqualTo(Season.EVENT);
        assertThat(calendar.seasonOn(LocalDate.parse("2026-08-16"))).isEqualTo(Season.EVENT);
        assertThat(calendar.seasonOn(LocalDate.parse("2026-08-17"))).isEqualTo(Season.HIGH);
        assertThat(calendar.seasonOn(LocalDate.parse("2026-09-15"))).isEqualTo(Season.HIGH);
    }

    @Test
    void everyDayOfTheSeededYearsIsInAtMostOnePeriod() {
        for (LocalDate day = LocalDate.parse("2026-01-01"); day.getYear() < 2028; day = day.plusDays(1)) {
            assertThat(periods.findCovering(day)).as("periods covering %s", day).hasSizeLessThanOrEqualTo(1);
        }
    }

    @Test
    void thePeriodAfterAnotherMayStartTheDayAfterItEnds() {
        periods.saveAndFlush(new SeasonPeriod(Season.MID, LocalDate.parse("2030-04-01"), LocalDate.parse("2030-06-14"), "Spring 2030"));
        periods.saveAndFlush(new SeasonPeriod(Season.HIGH, LocalDate.parse("2030-06-15"), LocalDate.parse("2030-09-15"), "Summer 2030"));

        assertThat(calendar.seasonOn(LocalDate.parse("2030-06-14"))).isEqualTo(Season.MID);
        assertThat(calendar.seasonOn(LocalDate.parse("2030-06-15"))).isEqualTo(Season.HIGH);
    }

    @Test
    void theDatabaseRefusesAPeriodThatSharesADayWithAnother() {
        periods.saveAndFlush(new SeasonPeriod(Season.HIGH, LocalDate.parse("2030-06-15"), LocalDate.parse("2030-09-15"), "Summer 2030"));
        SeasonPeriod festival = new SeasonPeriod(Season.EVENT, LocalDate.parse("2030-09-15"), LocalDate.parse("2030-09-17"), "Festival 2030");

        assertThatThrownBy(() -> periods.saveAndFlush(festival)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void aJulyDayCostsWhatScenarioS1Says() {
        PriceList.SeasonPrices prices = priceList.pricesOn(LocalDate.parse("2026-07-10"));

        assertThat(prices.centsOf(PassProduct.SINGLE_TRIP)).isEqualTo(250);
        assertThat(prices.centsOf(PassProduct.DAY)).isEqualTo(900);
    }

    @Test
    void everySeasonHasAPriceForEveryProduct() {
        for (String date : new String[] {"2026-01-10", "2026-05-10", "2026-07-10", "2026-08-15"}) {
            assertThat(priceList.pricesOn(LocalDate.parse(date)).centsByProduct()).hasSize(PassProduct.values().length);
        }
    }
}
