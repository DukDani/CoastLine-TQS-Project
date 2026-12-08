package pt.ua.coastline.pass;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.ZoneId;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import pt.ua.coastline.season.Season;

/** Something a tourist bought and paid for (US2.1): a single trip or a pass valid for some days (BR6). */
@Entity
@Table(name = "pass")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Pass {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_email", nullable = false, length = 254)
    private String userEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private PassProduct product;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 8)
    private Season season;

    @Column(name = "price_cents", nullable = false)
    private int priceCents;

    @Column(name = "payment_reference", nullable = false, length = 64)
    private String paymentReference;

    @Column(name = "purchased_at", nullable = false)
    private Instant purchasedAt;

    /** The first unlock with this pass; empty until then. */
    @Column(name = "started_at")
    private Instant startedAt;

    /** Last moment a pass can be used (BR6); empty for a single trip and before the first unlock. */
    @Column(name = "valid_until")
    private Instant validUntil;

    public Pass(String userEmail, PassProduct product, Season season, int priceCents, String paymentReference,
            Instant purchasedAt) {
        this.userEmail = userEmail;
        this.product = product;
        this.season = season;
        this.priceCents = priceCents;
        this.paymentReference = paymentReference;
        this.purchasedAt = purchasedAt;
    }

    public PassStatus statusAt(Instant now) {
        if (startedAt == null) {
            return PassStatus.NOT_STARTED;
        }
        if (product.isSingleTrip()) {
            return PassStatus.USED;
        }
        return now.isAfter(validUntil) ? PassStatus.EXPIRED : PassStatus.ACTIVE;
    }

    /** Whether an unlock at this moment can use this pass. */
    public boolean coversUnlockAt(Instant now) {
        PassStatus status = statusAt(now);
        return status == PassStatus.NOT_STARTED || status == PassStatus.ACTIVE;
    }

    /**
     * Records an unlock that uses this pass. The first one starts the validity (BR6) or, for a single trip, uses it
     * up; later unlocks within the validity change nothing.
     */
    public void recordUnlock(Instant unlockedAt, ZoneId zone) {
        if (!coversUnlockAt(unlockedAt)) {
            throw new IllegalStateException("Pass " + id + " cannot be used at " + unlockedAt);
        }
        if (startedAt == null) {
            startedAt = unlockedAt;
            validUntil = product.isSingleTrip() ? null : product.lastValidMoment(unlockedAt, zone);
        }
    }
}
