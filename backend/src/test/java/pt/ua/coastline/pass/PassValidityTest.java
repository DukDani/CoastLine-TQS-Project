package pt.ua.coastline.pass;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import pt.ua.coastline.season.Season;

/** BR6: a pass runs from its first unlock until 23:59 on its last day, in the town's time zone. */
class PassValidityTest {

    private static final ZoneId LISBON = ZoneId.of("Europe/Lisbon");
    private static final String TOURIST = "lena.passe@example.com";

    private static Instant lisbon(String localDateTime) {
        return LocalDateTime.parse(localDateTime).atZone(LISBON).toInstant();
    }

    private static Pass bought(PassProduct product) {
        return new Pass(TOURIST, product, Season.HIGH, 900, "sandbox-1", lisbon("2026-07-10T08:00:00"));
    }

    @ParameterizedTest
    @CsvSource({
        // first unlock,           product,   last valid moment (Lisbon)
        "2026-07-10T10:15:00, DAY,       2026-07-10T23:59:59",
        "2026-07-10T23:50:00, DAY,       2026-07-10T23:59:59",
        "2026-07-10T00:00:00, DAY,       2026-07-10T23:59:59",
        "2026-07-10T10:15:00, THREE_DAY, 2026-07-12T23:59:59",
        "2026-07-10T10:15:00, SEVEN_DAY, 2026-07-16T23:59:59",
        // across the change to summer time on 29 March: still 23:59 local time on the last day
        "2026-03-28T09:00:00, THREE_DAY, 2026-03-30T23:59:59",
    })
    void aPassLastsUntil2359OnItsLastDay(String firstUnlock, PassProduct product, String lastMoment) {
        assertThat(product.lastValidMoment(lisbon(firstUnlock), LISBON)).isEqualTo(lisbon(lastMoment));
    }

    @Test
    void theDayIsTheDayInLisbonNotInUtc() {
        // 23:30 UTC on 9 July is 00:30 on 10 July in Lisbon, so the day pass lasts the whole of 10 July
        Instant firstUnlock = Instant.parse("2026-07-09T23:30:00Z");

        assertThat(PassProduct.DAY.lastValidMoment(firstUnlock, LISBON)).isEqualTo(lisbon("2026-07-10T23:59:59"));
    }

    @Test
    void aSingleTripHasNoValidityPeriod() {
        assertThatThrownBy(() -> PassProduct.SINGLE_TRIP.lastValidMoment(Instant.EPOCH, LISBON))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void aPassNotYetUnlockedHasNotStartedAndCanBeUsedAnyDay() {
        Pass pass = bought(PassProduct.DAY);

        assertThat(pass.statusAt(lisbon("2026-08-01T12:00:00"))).isEqualTo(PassStatus.NOT_STARTED);
        assertThat(pass.coversUnlockAt(lisbon("2026-08-01T12:00:00"))).isTrue();
    }

    @Test
    void theFirstUnlockStartsTheValidity() {
        Pass pass = bought(PassProduct.DAY);

        pass.recordUnlock(lisbon("2026-07-10T10:15:00"), LISBON);

        assertThat(pass.getStartedAt()).isEqualTo(lisbon("2026-07-10T10:15:00"));
        assertThat(pass.getValidUntil()).isEqualTo(lisbon("2026-07-10T23:59:59"));
    }

    @Test
    void aPassIsActiveUntil2359AndExpiredAfterwards() {
        Pass pass = bought(PassProduct.DAY);
        pass.recordUnlock(lisbon("2026-07-10T10:15:00"), LISBON);

        assertThat(pass.statusAt(lisbon("2026-07-10T23:59:59"))).isEqualTo(PassStatus.ACTIVE);
        assertThat(pass.coversUnlockAt(lisbon("2026-07-10T23:59:59"))).isTrue();
        assertThat(pass.statusAt(lisbon("2026-07-11T00:00:00"))).isEqualTo(PassStatus.EXPIRED);
        assertThat(pass.coversUnlockAt(lisbon("2026-07-11T00:00:00"))).isFalse();
    }

    @Test
    void laterUnlocksKeepTheFirstUnlocksValidity() {
        Pass pass = bought(PassProduct.THREE_DAY);
        pass.recordUnlock(lisbon("2026-07-10T10:15:00"), LISBON);

        pass.recordUnlock(lisbon("2026-07-11T18:00:00"), LISBON);

        assertThat(pass.getStartedAt()).isEqualTo(lisbon("2026-07-10T10:15:00"));
        assertThat(pass.getValidUntil()).isEqualTo(lisbon("2026-07-12T23:59:59"));
    }

    @Test
    void aSingleTripIsUsedByItsUnlockAndCoversNoOther() {
        Pass pass = bought(PassProduct.SINGLE_TRIP);

        pass.recordUnlock(lisbon("2026-07-10T10:15:00"), LISBON);

        assertThat(pass.statusAt(lisbon("2026-07-10T10:16:00"))).isEqualTo(PassStatus.USED);
        assertThat(pass.getValidUntil()).isNull();
        assertThatThrownBy(() -> pass.recordUnlock(lisbon("2026-07-10T11:00:00"), LISBON))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void anExpiredPassCannotBeUsed() {
        Pass pass = bought(PassProduct.DAY);
        pass.recordUnlock(lisbon("2026-07-10T10:15:00"), LISBON);

        assertThatThrownBy(() -> pass.recordUnlock(lisbon("2026-07-11T09:00:00"), LISBON))
                .isInstanceOf(IllegalStateException.class);
    }
}
