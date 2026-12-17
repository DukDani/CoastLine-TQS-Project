package pt.ua.coastline.billing;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import pt.ua.coastline.pass.Deposit;
import pt.ua.coastline.pass.DepositRepository;
import pt.ua.coastline.pass.DepositStatus;
import pt.ua.coastline.pass.PassRepository;
import pt.ua.coastline.payment.PaymentGateway;
import pt.ua.coastline.payment.PaymentResult;
import pt.ua.coastline.payment.PaymentUnavailableException;
import pt.ua.coastline.trip.OvertimeCharge;
import pt.ua.coastline.trip.OvertimeChargeRepository;
import pt.ua.coastline.trip.OvertimeChargeStatus;
import pt.ua.coastline.trip.TripRepository;

/**
 * BR7 (US2.2): once a pass has ended, its deposit is settled. With nothing unpaid it is released whole; otherwise the
 * unpaid overtime of the pass's trips is taken from it, oldest first and as far as the deposit goes, and the provider
 * frees the rest. It lives apart from passes and trips because it needs both.
 */
@Slf4j
@Service
public class DepositSettlement {

    private final DepositRepository deposits;
    private final PassRepository passes;
    private final TripRepository trips;
    private final OvertimeChargeRepository overtime;
    private final PaymentGateway payments;
    private final TransactionTemplate transaction;
    private final Clock clock;

    public DepositSettlement(DepositRepository deposits, PassRepository passes, TripRepository trips,
            OvertimeChargeRepository overtime, PaymentGateway payments, PlatformTransactionManager transactions,
            Clock clock) {
        this.deposits = deposits;
        this.passes = passes;
        this.trips = trips;
        this.overtime = overtime;
        this.payments = payments;
        this.transaction = new TransactionTemplate(transactions);
        this.clock = clock;
    }

    /** Settles every held deposit whose pass has ended. Each one on its own, so one failure does not stop the rest. */
    @Scheduled(
            initialDelayString = "${coastline.passes.deposit-settle-interval:PT1M}",
            fixedDelayString = "${coastline.passes.deposit-settle-interval:PT1M}")
    public void settleDue() {
        for (Deposit deposit : deposits.findByStatus(DepositStatus.HELD)) {
            try {
                transaction.executeWithoutResult(status -> settleIfDue(deposit.getId()));
            } catch (PaymentUnavailableException e) {
                // nothing was marked, so the next run tries again
                log.warn("Deposit {} could not be settled now", deposit.getId(), e);
            }
        }
    }

    private void settleIfDue(Long depositId) {
        Deposit deposit = deposits.findByIdForUpdate(depositId).orElse(null);
        Instant now = clock.instant();
        if (deposit == null || deposit.getStatus() != DepositStatus.HELD || !passHasEnded(deposit, now)) {
            return;
        }
        List<OvertimeCharge> taken = fitting(deposit,
                overtime.findByPassIdAndStatusOrderByChargedAtAscIdAsc(deposit.getPassId(), OvertimeChargeStatus.UNPAID));
        int cents = taken.stream().mapToInt(OvertimeCharge::getAmountCents).sum();
        if (cents == 0) {
            payments.release(deposit.getHoldReference());
            deposit.release(now);
            return;
        }
        PaymentResult capture = payments.capture(deposit.getHoldReference(), cents);
        if (!capture.approved()) {
            log.warn("Deposit {} could not be captured: {}", deposit.getId(), capture.declineReason());
            return;
        }
        deposit.capture(cents, now);
        taken.forEach(charge -> charge.paidFromDeposit(deposit.getHoldReference()));
    }

    private boolean passHasEnded(Deposit deposit, Instant now) {
        return passes.findById(deposit.getPassId())
                .map(pass -> pass.hasEndedAt(now, trips.existsByPassIdAndEndedAtIsNull(pass.getId())))
                .orElse(true);
    }

    /** The unpaid charges, oldest first, that fit in the deposit; a charge that does not fit whole stays unpaid. */
    private static List<OvertimeCharge> fitting(Deposit deposit, List<OvertimeCharge> unpaid) {
        List<OvertimeCharge> taken = new ArrayList<>();
        int left = deposit.getAmountCents();
        for (OvertimeCharge charge : unpaid) {
            if (charge.getAmountCents() <= left) {
                taken.add(charge);
                left -= charge.getAmountCents();
            }
        }
        return taken;
    }
}
