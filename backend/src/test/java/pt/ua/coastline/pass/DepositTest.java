package pt.ua.coastline.pass;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pt.ua.coastline.season.Season;

/** BR7: a deposit is settled once, released whole or with part of it taken; and when a pass has ended. */
class DepositTest {

    private static final Instant AT = Instant.parse("2026-07-12T00:01:00Z");

    private final Deposit deposit = new Deposit(1L, "ines.caucao@example.com", 2000, "sandbox_hold_1", AT);

    @Test
    void aReleasedDepositTakesNothing() {
        deposit.release(AT);

        assertThat(deposit.getStatus()).isEqualTo(DepositStatus.RELEASED);
        assertThat(deposit.getCapturedCents()).isZero();
        assertThat(deposit.getSettledAt()).isEqualTo(AT);
    }

    @Test
    void aCapturedDepositRecordsWhatWasTaken() {
        deposit.capture(300, AT);

        assertThat(deposit.getStatus()).isEqualTo(DepositStatus.CAPTURED);
        assertThat(deposit.getCapturedCents()).isEqualTo(300);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 2001})
    void aCaptureTakesSomethingAndNoMoreThanTheDeposit(int cents) {
        assertThatThrownBy(() -> deposit.capture(cents, AT)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aDepositIsSettledOnlyOnce() {
        deposit.release(AT);

        assertThatThrownBy(() -> deposit.capture(300, AT)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void aDayPassEndsAfterItsLastValidMoment() {
        Pass day = new Pass("ines.caucao@example.com", PassProduct.DAY, Season.HIGH, 900, "x",
                Instant.parse("2026-07-11T08:00:00Z"));
        day.recordUnlock(Instant.parse("2026-07-11T09:00:00Z"), ZoneId.of("Europe/Lisbon"));

        assertThat(day.hasEndedAt(Instant.parse("2026-07-11T20:00:00Z"), false)).isFalse();
        assertThat(day.hasEndedAt(Instant.parse("2026-07-11T23:00:01Z"), false)).isTrue();
    }

    @Test
    void aSingleTripEndsWithTheTripItPaidFor() {
        Pass single = new Pass("ines.caucao@example.com", PassProduct.SINGLE_TRIP, Season.HIGH, 300, "x",
                Instant.parse("2026-07-11T08:00:00Z"));
        single.recordUnlock(Instant.parse("2026-07-11T09:00:00Z"), ZoneId.of("Europe/Lisbon"));

        assertThat(single.hasEndedAt(AT, true)).isFalse();
        assertThat(single.hasEndedAt(AT, false)).isTrue();
    }

    @Test
    void aPassNotYetUsedHasNotEnded() {
        Pass unused = new Pass("ines.caucao@example.com", PassProduct.DAY, Season.HIGH, 900, "x", AT);

        assertThat(unused.hasEndedAt(AT, false)).isFalse();
    }
}
