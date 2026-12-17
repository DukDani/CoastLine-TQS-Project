package pt.ua.coastline.pass;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import pt.ua.coastline.payment.PaymentGateway;
import pt.ua.coastline.payment.PaymentRequest;
import pt.ua.coastline.payment.PaymentResult;
import pt.ua.coastline.payment.PaymentUnavailableException;
import pt.ua.coastline.season.Season;

/** BR7: the first unlock of a pass holds EUR 20 on the card it was bought with. */
@ExtendWith(MockitoExtension.class)
class DepositServiceTest {

    private static final String TOURIST = "ines.caucao@example.com";
    private static final Instant UNLOCK = Instant.parse("2026-07-11T09:00:00Z");

    @Mock
    private DepositRepository deposits;

    @Mock
    private PaymentGateway payments;

    private DepositService service;

    @BeforeEach
    void setUp() {
        service = new DepositService(deposits, payments, 2000);
        // the unlock's transaction, whose outcome decides whether the hold stays
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void tearDown() {
        TransactionSynchronizationManager.clearSynchronization();
    }

    private static Pass boughtWith(String paymentMethod) {
        return new Pass(TOURIST, PassProduct.DAY, Season.HIGH, 900, "sandbox_x", UNLOCK.minusSeconds(3600),
                paymentMethod);
    }

    @Test
    void theFirstUnlockHoldsTheDepositOnThePassesCard() {
        when(payments.hold(any())).thenReturn(PaymentResult.approved("sandbox_hold_1"));

        service.holdFor(boughtWith("pm_card_visa"), UNLOCK);

        ArgumentCaptor<PaymentRequest> request = forClass(PaymentRequest.class);
        verify(payments).hold(request.capture());
        assertThat(request.getValue().amountCents()).isEqualTo(2000);
        assertThat(request.getValue().paymentMethod()).isEqualTo("pm_card_visa");
        ArgumentCaptor<Deposit> saved = forClass(Deposit.class);
        verify(deposits).save(saved.capture());
        assertThat(saved.getValue().getStatus()).isEqualTo(DepositStatus.HELD);
        assertThat(saved.getValue().getHoldReference()).isEqualTo("sandbox_hold_1");
        assertThat(saved.getValue().getHeldAt()).isEqualTo(UNLOCK);
    }

    @Test
    void aPassThatAlreadyHasADepositHoldsNoSecondOne() {
        when(deposits.existsByPassId(any())).thenReturn(true);

        service.holdFor(boughtWith("pm_card_visa"), UNLOCK);

        verifyNoInteractions(payments);
        verify(deposits, never()).save(any());
    }

    @Test
    void aPassBoughtBeforeDepositsExistedHasNoCardToHoldOn() {
        service.holdFor(boughtWith(null), UNLOCK);

        verifyNoInteractions(payments, deposits);
    }

    @Test
    void aDeclinedHoldRefusesTheUnlock() {
        when(payments.hold(any())).thenReturn(PaymentResult.declined("Your card was declined."));

        assertThatThrownBy(() -> service.holdFor(boughtWith("pm_card_chargeDeclined"), UNLOCK))
                .isInstanceOf(PaymentDeclinedException.class)
                .hasMessageContaining("declined");
        verify(deposits, never()).save(any());
    }

    @Test
    void anUnlockThatIsUndoneReleasesItsHold() {
        when(payments.hold(any())).thenReturn(PaymentResult.approved("sandbox_hold_1"));
        service.holdFor(boughtWith("pm_card_visa"), UNLOCK);

        complete(TransactionSynchronization.STATUS_ROLLED_BACK);

        verify(payments).release("sandbox_hold_1");
    }

    @Test
    void anUnlockThatGoesThroughKeepsItsHold() {
        when(payments.hold(any())).thenReturn(PaymentResult.approved("sandbox_hold_1"));
        service.holdFor(boughtWith("pm_card_visa"), UNLOCK);

        complete(TransactionSynchronization.STATUS_COMMITTED);

        verify(payments, never()).release(any());
    }

    @Test
    void aReleaseTheProviderRefusesAfterAnUndoneUnlockIsOnlyLogged() {
        when(payments.hold(any())).thenReturn(PaymentResult.approved("sandbox_hold_1"));
        doThrow(new PaymentUnavailableException("down", null)).when(payments).release("sandbox_hold_1");
        service.holdFor(boughtWith("pm_card_visa"), UNLOCK);

        complete(TransactionSynchronization.STATUS_ROLLED_BACK);

        verify(payments).release("sandbox_hold_1");
    }

    private static void complete(int status) {
        TransactionSynchronizationManager.getSynchronizations().forEach(sync -> sync.afterCompletion(status));
    }
}
