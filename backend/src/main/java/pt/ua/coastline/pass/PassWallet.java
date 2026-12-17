package pt.ua.coastline.pass;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** US2.1, BR6: picks what pays for an unlock and records the unlock on it. */
@Service
@RequiredArgsConstructor
public class PassWallet {

    private final PassRepository passes;
    private final DepositService deposits;
    private final Clock clock;

    /**
     * Uses a pass for an unlock at {@code unlockedAt}. A pass that has already started is used first, the one ending
     * soonest, so nothing new starts while a running pass still covers the ride; otherwise the oldest unused
     * purchase, whose first unlock starts its validity (BR6) or uses up a single trip and holds the deposit (BR7).
     * Runs inside the unlock's transaction, so a refused unlock leaves the pass untouched.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public Pass useForUnlock(String userEmail, Instant unlockedAt) {
        List<Pass> mine = passes.findByUserEmailForUpdate(userEmail);
        Pass chosen = running(mine, unlockedAt)
                .or(() -> notStarted(mine, unlockedAt))
                .orElseThrow(() -> new NoValidPassException(userEmail));
        chosen.recordUnlock(unlockedAt, clock.getZone());
        deposits.holdFor(chosen, unlockedAt);
        return chosen;
    }

    private static Optional<Pass> running(List<Pass> mine, Instant at) {
        return mine.stream()
                .filter(pass -> pass.statusAt(at) == PassStatus.ACTIVE)
                .min(Comparator.comparing(Pass::getValidUntil));
    }

    private static Optional<Pass> notStarted(List<Pass> mine, Instant at) {
        // the list is oldest first
        return mine.stream().filter(pass -> pass.statusAt(at) == PassStatus.NOT_STARTED).findFirst();
    }
}
