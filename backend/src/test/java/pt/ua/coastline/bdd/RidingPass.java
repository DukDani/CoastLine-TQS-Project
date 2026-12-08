package pt.ua.coastline.bdd;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import pt.ua.coastline.pass.Pass;
import pt.ua.coastline.pass.PassProduct;
import pt.ua.coastline.pass.PassRepository;
import pt.ua.coastline.season.Season;

/**
 * Unlocking needs a pass (US2.1). Scenarios about rides, ends of trips and KPIs are not about buying, so their tourists
 * hold an unused 7-day pass; buying and validity are covered by buy_pass.feature. Each step class keeps one of these
 * and calls {@link #removeAll()} after its scenario.
 */
final class RidingPass {

    private final PassRepository passes;
    private final Set<String> holders = new HashSet<>();

    RidingPass(PassRepository passes) {
        this.passes = passes;
    }

    void giveTo(String email) {
        if (holders.add(email)) {
            passes.save(new Pass(email, PassProduct.SEVEN_DAY, Season.HIGH, 4000, "bdd-riding-pass", Instant.now()));
        }
    }

    void removeAll() {
        holders.forEach(email -> passes.deleteAll(passes.findByUserEmailOrderByPurchasedAtDesc(email)));
        holders.clear();
    }
}
