package pt.ua.coastline.pass;

import java.time.Instant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import pt.ua.coastline.payment.PaymentGateway;
import pt.ua.coastline.payment.PaymentRequest;
import pt.ua.coastline.payment.PaymentResult;
import pt.ua.coastline.payment.PaymentUnavailableException;

/** BR7 (US2.2): holds the deposit on a pass's card at its first unlock. Settling it is {@code DepositSettlement}. */
@Slf4j
@Service
public class DepositService {

    private final DepositRepository deposits;
    private final PaymentGateway payments;
    private final int depositCents;

    public DepositService(
            DepositRepository deposits,
            PaymentGateway payments,
            @Value("${coastline.passes.deposit-hold-cents:2000}") int depositCents) {
        this.deposits = deposits;
        this.payments = payments;
        this.depositCents = depositCents;
    }

    /**
     * Holds the deposit for {@code pass} unless it already has one, so only its first unlock holds it. A declined
     * hold refuses the unlock. The hold is placed inside the unlock's transaction because the unlock must not happen
     * without it; if that transaction is then rolled back, the hold is released again.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void holdFor(Pass pass, Instant at) {
        if (pass.getPaymentMethod() == null || deposits.existsByPassId(pass.getId())) {
            // bought before deposits existed (no card to hold on), or not its first unlock
            return;
        }
        PaymentResult hold = payments.hold(new PaymentRequest(pass.getUserEmail(), depositCents, PassService.CURRENCY,
                "CoastLine deposit", pass.getPaymentMethod()));
        if (!hold.approved()) {
            throw new PaymentDeclinedException(hold.declineReason());
        }
        releaseIfRolledBack(hold.reference());
        deposits.save(new Deposit(pass.getId(), pass.getUserEmail(), depositCents, hold.reference(), at));
    }

    private void releaseIfRolledBack(String holdReference) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    try {
                        payments.release(holdReference);
                    } catch (PaymentUnavailableException e) {
                        // the provider lets an uncaptured hold lapse on its own, so this only frees it later
                        log.warn("Could not release hold {} of an unlock that was undone", holdReference, e);
                    }
                }
            }
        });
    }
}
