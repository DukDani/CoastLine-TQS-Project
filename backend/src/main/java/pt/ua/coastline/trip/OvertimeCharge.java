package pt.ua.coastline.trip;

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

/** BR5 (US2.2): the overtime of one trip, charged when the trip ends. */
@Entity
@Table(name = "overtime_charge")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OvertimeCharge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "trip_id", nullable = false, unique = true)
    private Long tripId;

    /** The pass whose deposit covers the charge if the card declines it; empty for trips without a pass. */
    @Column(name = "pass_id")
    private Long passId;

    @Column(name = "user_email", nullable = false, length = 254)
    private String userEmail;

    @Column(nullable = false)
    private int minutes;

    @Column(name = "amount_cents", nullable = false)
    private int amountCents;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 8)
    private OvertimeChargeStatus status;

    /** The card charge, or the deposit hold it was taken from; empty while unpaid. */
    @Column(name = "payment_reference", length = 64)
    private String paymentReference;

    @Column(name = "charged_at", nullable = false)
    private Instant chargedAt;

    private OvertimeCharge(Trip trip, int minutes, int amountCents, OvertimeChargeStatus status, String reference,
            Instant at) {
        this.tripId = trip.getId();
        this.passId = trip.getPassId();
        this.userEmail = trip.getUserEmail();
        this.minutes = minutes;
        this.amountCents = amountCents;
        this.status = status;
        this.paymentReference = reference;
        this.chargedAt = at;
    }

    public static OvertimeCharge paid(Trip trip, int minutes, int amountCents, String reference, Instant at) {
        return new OvertimeCharge(trip, minutes, amountCents, OvertimeChargeStatus.PAID, reference, at);
    }

    public static OvertimeCharge unpaid(Trip trip, int minutes, int amountCents, Instant at) {
        return new OvertimeCharge(trip, minutes, amountCents, OvertimeChargeStatus.UNPAID, null, at);
    }

    /** BR7: the charge was taken from the deposit held under {@code holdReference}. */
    public void paidFromDeposit(String holdReference) {
        if (status != OvertimeChargeStatus.UNPAID) {
            throw new IllegalStateException("Overtime charge " + id + " is already paid");
        }
        this.status = OvertimeChargeStatus.PAID;
        this.paymentReference = holdReference;
    }
}
