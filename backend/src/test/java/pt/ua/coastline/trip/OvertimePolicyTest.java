package pt.ua.coastline.trip;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import pt.ua.coastline.rules.TripRulesService;

/** BR5: 120 minutes allowed, EUR 0.20 a minute beyond them once a trip is more than 5 minutes over. */
class OvertimePolicyTest {

    private final OvertimePolicy policy = new OvertimePolicy(120, 5, 20);

    @ParameterizedTest(name = "{0} s -> {1} min charged, {2} cents")
    @CsvSource({
            "0, 0, 0",
            "7200, 0, 0",       // exactly the maximum
            "7500, 0, 0",       // the last second of the grace period
            "7501, 6, 120",     // a started minute counts: 126 minutes, 6 beyond the maximum
            "7560, 6, 120",
            "9000, 30, 600"
    })
    void overtimeIsChargedOnlyBeyondTheGracePeriodBR5(long seconds, long minutes, long cents) {
        Duration duration = Duration.ofSeconds(seconds);

        assertThat(policy.overtimeMinutes(duration)).isEqualTo(minutes);
        assertThat(policy.overtimeCents(duration)).isEqualTo(cents);
    }

    @Test
    void aStartedMinuteCountsAsAWholeOne() {
        assertThat(OvertimePolicy.minutes(Duration.ofSeconds(61))).isEqualTo(2);
        assertThat(OvertimePolicy.minutes(Duration.ofSeconds(60))).isEqualTo(1);
        assertThat(OvertimePolicy.minutes(Duration.ZERO)).isZero();
    }

    @Test
    void aNegativeDurationIsNoTime() {
        assertThat(OvertimePolicy.minutes(Duration.ofSeconds(-30))).isZero();
        assertThat(policy.overtimeCents(Duration.ofSeconds(-30))).isZero();
    }

    @Test
    void theMaximumAndPriceComeFromTheSettings() {
        OvertimePolicy shorter = new OvertimePolicy(60, 0, 50);

        assertThat(shorter.overtimeCents(Duration.ofMinutes(61))).isEqualTo(50);
    }

    private static final Instant START = Instant.parse("2026-07-11T10:00:00Z");

    @ParameterizedTest(name = "booked for {0} min, ridden {1} min -> {2} min charged")
    @CsvSource({
        "30, 35, 0",
        "30, 36, 6",
        "30, 40, 10",
        // a booking longer than the maximum does not extend it
        "180, 126, 6",
        // a booking that ended before the unlock allows no time, only the grace period
        "-10, 5, 0",
        "-10, 6, 6"
    })
    void aBookedTripMayRunUntilTheBookingEndsIfThatIsSoonerBR5(long bookedMinutes, long riddenMinutes, long charged) {
        Instant bookedUntil = START.plus(Duration.ofMinutes(bookedMinutes));
        Instant ended = START.plus(Duration.ofMinutes(riddenMinutes));

        assertThat(policy.overtimeMinutes(START, ended, bookedUntil, null)).isEqualTo(charged);
    }

    @ParameterizedTest(name = "unbooked, ridden {0} s -> {1} min charged")
    @CsvSource({"7200, 0", "7500, 0", "7501, 6", "9000, 30"})
    void anUnbookedTripMayRunTheMaximumBR5(long seconds, long charged) {
        assertThat(policy.overtimeMinutes(START, START.plusSeconds(seconds), null, null)).isEqualTo(charged);
    }

    @Test
    void overtimeCostsTwentyCentsAMinute() {
        assertThat(policy.centsFor(6)).isEqualTo(120);
    }

    @Test
    void theMaximumComesFromTheManagersRulesAndAChangeAppliesAtOnceBR5() {
        TripRulesService rules = mock(TripRulesService.class);
        when(rules.maxTripMinutes()).thenReturn(120, 90);
        OvertimePolicy fromRules = new OvertimePolicy(rules, 5, 20);

        assertThat(fromRules.overtimeCents(Duration.ofMinutes(100))).isZero();
        assertThat(fromRules.overtimeCents(Duration.ofMinutes(100))).isEqualTo(200);
    }

    @Test
    void aTripKeepsTheMaximumInForceWhenItEndedBR5() {
        TripRulesService rules = mock(TripRulesService.class);
        when(rules.maxTripMinutes()).thenReturn(90);
        OvertimePolicy policy = new OvertimePolicy(rules, 5, 20);

        assertThat(policy.overtimeCents(Duration.ofMinutes(100), 120)).isZero();
        assertThat(policy.overtimeCents(Duration.ofMinutes(100), null)).isEqualTo(200);
        assertThat(policy.currentMaxMinutes()).isEqualTo(90);
    }

    @Test
    void aBookedTripUsesTheMaximumItRecordedWhenTheBookingIsLongerBR5() {
        Instant bookedUntil = START.plus(Duration.ofMinutes(180));

        assertThat(policy.overtimeMinutes(START, START.plus(Duration.ofMinutes(100)), bookedUntil, 90)).isEqualTo(10);
    }
}
