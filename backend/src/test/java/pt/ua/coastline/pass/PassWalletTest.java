package pt.ua.coastline.pass;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pt.ua.coastline.season.Season;

/** US2.1, BR6: what pays for an unlock, and that the first unlock starts a pass. */
@ExtendWith(MockitoExtension.class)
class PassWalletTest {

    private static final ZoneId LISBON = ZoneId.of("Europe/Lisbon");
    private static final String TOURIST = "lena.passe@example.com";
    private static final Instant UNLOCK = lisbon("2026-07-11T10:00:00");

    @Mock
    private PassRepository passes;

    @Mock
    private DepositService deposits;

    private PassWallet wallet;

    private static Instant lisbon(String localDateTime) {
        return LocalDateTime.parse(localDateTime).atZone(LISBON).toInstant();
    }

    private static Pass bought(PassProduct product, String purchasedAt) {
        return new Pass(TOURIST, product, Season.HIGH, 900, "sandbox_x", lisbon(purchasedAt));
    }

    @BeforeEach
    void setUp() {
        wallet = new PassWallet(passes, deposits, Clock.fixed(UNLOCK, LISBON));
    }

    @Test
    void withNothingBoughtTheUnlockIsRefused() {
        when(passes.findByUserEmailForUpdate(TOURIST)).thenReturn(List.of());

        assertThatThrownBy(() -> wallet.useForUnlock(TOURIST, UNLOCK)).isInstanceOf(NoValidPassException.class);
        verifyNoInteractions(deposits);
    }

    @Test
    void theFirstUnlockStartsAPassUntil2359() {
        Pass day = bought(PassProduct.DAY, "2026-07-10T09:00:00");
        when(passes.findByUserEmailForUpdate(TOURIST)).thenReturn(List.of(day));

        Pass used = wallet.useForUnlock(TOURIST, UNLOCK);

        assertThat(used).isSameAs(day);
        assertThat(day.getStartedAt()).isEqualTo(UNLOCK);
        assertThat(day.getValidUntil()).isEqualTo(lisbon("2026-07-11T23:59:59"));
        verify(deposits).holdFor(day, UNLOCK);
    }

    @Test
    void aRunningPassIsUsedBeforeANewOneStarts() {
        Pass newer = bought(PassProduct.SEVEN_DAY, "2026-07-10T09:00:00");
        Pass running = bought(PassProduct.DAY, "2026-07-11T08:00:00");
        running.recordUnlock(lisbon("2026-07-11T08:30:00"), LISBON);
        when(passes.findByUserEmailForUpdate(TOURIST)).thenReturn(List.of(newer, running));

        assertThat(wallet.useForUnlock(TOURIST, UNLOCK)).isSameAs(running);
        assertThat(newer.getStartedAt()).isNull();
    }

    @Test
    void withNoPassRunningTheOldestUnusedPurchaseIsUsed() {
        Pass oldest = bought(PassProduct.SINGLE_TRIP, "2026-07-09T09:00:00");
        Pass newer = bought(PassProduct.DAY, "2026-07-10T09:00:00");
        when(passes.findByUserEmailForUpdate(TOURIST)).thenReturn(List.of(oldest, newer));

        assertThat(wallet.useForUnlock(TOURIST, UNLOCK)).isSameAs(oldest);
        assertThat(oldest.statusAt(UNLOCK)).isEqualTo(PassStatus.USED);
        assertThat(newer.getStartedAt()).isNull();
    }

    @Test
    void anExpiredPassAndAUsedSingleTripDoNotCoverAnUnlock() {
        Pass expired = bought(PassProduct.DAY, "2026-07-09T09:00:00");
        expired.recordUnlock(lisbon("2026-07-09T10:00:00"), LISBON);
        Pass used = bought(PassProduct.SINGLE_TRIP, "2026-07-10T09:00:00");
        used.recordUnlock(lisbon("2026-07-10T10:00:00"), LISBON);
        when(passes.findByUserEmailForUpdate(TOURIST)).thenReturn(List.of(expired, used));

        assertThatThrownBy(() -> wallet.useForUnlock(TOURIST, UNLOCK)).isInstanceOf(NoValidPassException.class);
    }
}
