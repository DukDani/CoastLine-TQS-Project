package pt.ua.coastline.trip;

import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.coastline.pass.Pass;
import pt.ua.coastline.pass.PassRepository;
import pt.ua.coastline.payment.PaymentGateway;
import pt.ua.coastline.payment.PaymentRequest;
import pt.ua.coastline.payment.PaymentResult;
import pt.ua.coastline.payment.PaymentUnavailableException;

/**
 * BR5 (US2.2): charges a trip's overtime to the card of the pass it used when the trip ends. A declined or failed
 * charge never keeps the vehicle from being returned: the charge is kept as UNPAID and taken from the deposit when
 * the pass ends (BR7).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OvertimeBilling {

    private final OvertimePolicy policy;
    private final OvertimeChargeRepository charges;
    private final PassRepository passes;
    private final PaymentGateway payments;

    /** The maximum in force now, which a trip keeps when it ends so its overtime never changes later (BR5). */
    public int currentMaxMinutes() {
        return policy.currentMaxMinutes();
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void chargeFor(Trip trip) {
        Instant endedAt = trip.getEndedAt();
        long minutes = policy.overtimeMinutes(trip.getStartedAt(), endedAt, trip.getBookedUntil(),
                trip.getMaxTripMinutes());
        if (minutes == 0) {
            return;
        }
        int cents = Math.toIntExact(policy.centsFor(minutes));
        String paymentMethod = trip.getPassId() == null ? null
                : passes.findById(trip.getPassId()).map(Pass::getPaymentMethod).orElse(null);
        if (paymentMethod == null) {
            charges.save(OvertimeCharge.unpaid(trip, (int) minutes, cents, endedAt));
            return;
        }
        charges.save(charge(trip, (int) minutes, cents, paymentMethod));
    }

    private OvertimeCharge charge(Trip trip, int minutes, int cents, String paymentMethod) {
        try {
            PaymentResult result = payments.charge(new PaymentRequest(trip.getUserEmail(), cents, "EUR",
                    "CoastLine overtime, " + minutes + " min on " + trip.getVehicleCode(), paymentMethod));
            if (result.approved()) {
                return OvertimeCharge.paid(trip, minutes, cents, result.reference(), trip.getEndedAt());
            }
            log.info("Overtime of trip {} declined: {}", trip.getId(), result.declineReason());
        } catch (PaymentUnavailableException e) {
            log.warn("Overtime of trip {} could not be charged now", trip.getId(), e);
        }
        return OvertimeCharge.unpaid(trip, minutes, cents, trip.getEndedAt());
    }
}
