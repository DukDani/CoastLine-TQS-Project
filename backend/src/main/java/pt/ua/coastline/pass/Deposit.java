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
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** BR7: the deposit held on a pass's card from its first unlock until the pass ends (US2.2). */
@Entity
@Table(name = "deposit")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Deposit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pass_id", nullable = false, unique = true)
    private Long passId;

    @Column(name = "user_email", nullable = false, length = 254)
    private String userEmail;

    @Column(name = "amount_cents", nullable = false)
    private int amountCents;

    /** The provider's reference of the hold, needed to capture or release it. */
    @Column(name = "hold_reference", nullable = false, length = 64)
    private String holdReference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 8)
    private DepositStatus status;

    /** What was taken from the deposit for unpaid charges; the rest went back to the tourist. */
    @Column(name = "captured_cents", nullable = false)
    private int capturedCents;

    @Column(name = "held_at", nullable = false)
    private Instant heldAt;

    @Column(name = "settled_at")
    private Instant settledAt;

    public Deposit(Long passId, String userEmail, int amountCents, String holdReference, Instant heldAt) {
        this.passId = passId;
        this.userEmail = userEmail;
        this.amountCents = amountCents;
        this.holdReference = holdReference;
        this.heldAt = heldAt;
        this.status = DepositStatus.HELD;
    }

    /** Nothing was unpaid: the whole deposit goes back. */
    public void release(Instant at) {
        settle(DepositStatus.RELEASED, 0, at);
    }

    /** {@code cents} were taken for unpaid charges; the provider frees the rest. */
    public void capture(int cents, Instant at) {
        if (cents <= 0 || cents > amountCents) {
            throw new IllegalArgumentException("Cannot take " + cents + " cents from a deposit of " + amountCents);
        }
        settle(DepositStatus.CAPTURED, cents, at);
    }

    private void settle(DepositStatus outcome, int cents, Instant at) {
        if (status != DepositStatus.HELD) {
            throw new IllegalStateException("Deposit " + id + " is already " + status);
        }
        this.status = outcome;
        this.capturedCents = cents;
        this.settledAt = at;
    }
}
