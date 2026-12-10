package pt.ua.coastline.zone;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pt.ua.coastline.season.Season;
import pt.ua.coastline.season.SeasonCalendar;

/** BR3 and BR8: a zone's cap follows the season of the date (scenario S4: beach 30 low, 60 high). */
@ExtendWith(MockitoExtension.class)
class ZoneCapsTest {

    private static final LocalDate JANUARY = LocalDate.parse("2026-01-10");
    private static final LocalDate JULY = LocalDate.parse("2026-07-10");

    @Mock
    private SeasonCalendar calendar;

    @Mock
    private ZoneCapRepository caps;

    @InjectMocks
    private ZoneCaps zoneCaps;

    @Test
    void theBeachCapRisesFromThirtyInLowSeasonToSixtyInHighSeason() {
        when(calendar.seasonOn(JANUARY)).thenReturn(Season.LOW);
        when(calendar.seasonOn(JULY)).thenReturn(Season.HIGH);
        when(caps.findByKeyZoneCodeAndKeySeason("BEACH", Season.LOW))
                .thenReturn(Optional.of(new ZoneCap("BEACH", Season.LOW, 30)));
        when(caps.findByKeyZoneCodeAndKeySeason("BEACH", Season.HIGH))
                .thenReturn(Optional.of(new ZoneCap("BEACH", Season.HIGH, 60)));

        assertThat(zoneCaps.capOn("BEACH", JANUARY)).isEqualTo(new ZoneCaps.ZoneCapOnDate("BEACH", Season.LOW, 30));
        assertThat(zoneCaps.capOn("BEACH", JULY)).isEqualTo(new ZoneCaps.ZoneCapOnDate("BEACH", Season.HIGH, 60));
    }

    @Test
    void aZoneWithoutACapForTheSeasonIsASetupError() {
        when(calendar.seasonOn(JULY)).thenReturn(Season.EVENT);
        when(caps.findByKeyZoneCodeAndKeySeason("BEACH", Season.EVENT)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> zoneCaps.capOn("BEACH", JULY))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Zone BEACH has no EVENT cap");
    }
}
