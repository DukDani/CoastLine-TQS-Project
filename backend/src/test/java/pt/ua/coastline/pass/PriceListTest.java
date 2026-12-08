package pt.ua.coastline.pass;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pt.ua.coastline.season.Season;
import pt.ua.coastline.season.SeasonCalendar;

/** BR8: prices follow the season of the date. */
@ExtendWith(MockitoExtension.class)
class PriceListTest {

    private static final LocalDate JULY_DAY = LocalDate.parse("2026-07-10");

    @Mock
    private SeasonCalendar calendar;

    @Mock
    private PassPriceRepository prices;

    @InjectMocks
    private PriceList priceList;

    @Test
    void pricesComeFromTheSeasonOfTheDate() {
        when(calendar.seasonOn(JULY_DAY)).thenReturn(Season.HIGH);
        when(prices.findByKeySeason(Season.HIGH)).thenReturn(List.of(
                new PassPrice(PassProduct.SINGLE_TRIP, Season.HIGH, 250),
                new PassPrice(PassProduct.DAY, Season.HIGH, 900),
                new PassPrice(PassProduct.THREE_DAY, Season.HIGH, 2200),
                new PassPrice(PassProduct.SEVEN_DAY, Season.HIGH, 4000)));

        PriceList.SeasonPrices result = priceList.pricesOn(JULY_DAY);

        assertThat(result.season()).isEqualTo(Season.HIGH);
        assertThat(result.centsOf(PassProduct.SINGLE_TRIP)).isEqualTo(250);
        assertThat(result.centsOf(PassProduct.DAY)).isEqualTo(900);
    }

    @Test
    void aSeasonWithoutThePriceOfEveryProductIsAConfigurationError() {
        when(calendar.seasonOn(JULY_DAY)).thenReturn(Season.MID);
        when(prices.findByKeySeason(Season.MID)).thenReturn(List.of(new PassPrice(PassProduct.DAY, Season.MID, 750)));

        assertThatThrownBy(() -> priceList.pricesOn(JULY_DAY))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("MID");
    }
}
