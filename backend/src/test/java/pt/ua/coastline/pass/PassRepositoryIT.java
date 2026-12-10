package pt.ua.coastline.pass;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import pt.ua.coastline.TestcontainersConfiguration;
import pt.ua.coastline.season.Season;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class PassRepositoryIT {

    private static final String TOURIST = "rui.passe@example.com";

    @Autowired
    private PassRepository passes;

    @Test
    void aTouristsPassesComeNewestFirstWithTheirValidity() {
        Pass older = new Pass(TOURIST, PassProduct.DAY, Season.HIGH, 900, "sandbox-a", Instant.parse("2026-07-01T09:00:00Z"));
        older.recordUnlock(Instant.parse("2026-07-01T10:00:00Z"), ZoneId.of("Europe/Lisbon"));
        passes.save(older);
        passes.save(new Pass(TOURIST, PassProduct.SINGLE_TRIP, Season.LOW, 150, "sandbox-b", Instant.parse("2026-12-01T09:00:00Z")));
        passes.save(new Pass("other.passe@example.com", PassProduct.DAY, Season.LOW, 600, "sandbox-c", Instant.parse("2026-12-02T09:00:00Z")));
        passes.flush();

        var mine = passes.findByUserEmailOrderByPurchasedAtDesc(TOURIST);

        assertThat(mine).extracting(Pass::getProduct).containsExactly(PassProduct.SINGLE_TRIP, PassProduct.DAY);
        assertThat(mine.get(1).getValidUntil()).isEqualTo(Instant.parse("2026-07-01T22:59:59Z"));
    }
}
