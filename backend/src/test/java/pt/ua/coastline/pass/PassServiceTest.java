package pt.ua.coastline.pass;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pt.ua.coastline.payment.PaymentGateway;
import pt.ua.coastline.payment.PaymentRequest;
import pt.ua.coastline.payment.PaymentResult;
import pt.ua.coastline.season.Season;

/** US2.1: compare the products at today's season prices and buy one; a declined card buys nothing. */
@ExtendWith(MockitoExtension.class)
class PassServiceTest {

    private static final String TOURIST = "lena.passe@example.com";
    private static final Instant NOW = Instant.parse("2026-07-10T09:00:00Z");
    private static final LocalDate TODAY = LocalDate.parse("2026-07-10");

    @Mock
    private PriceList priceList;

    @Mock
    private PaymentGateway payments;

    @Mock
    private PassRepository passes;

    private PassService service;

    @BeforeEach
    void setUp() {
        service = new PassService(priceList, payments, passes, Clock.fixed(NOW, ZoneId.of("Europe/Lisbon")));
    }

    private void todayIsHighSeason() {
        Map<PassProduct, Integer> cents = new EnumMap<>(PassProduct.class);
        cents.putAll(Map.of(PassProduct.SINGLE_TRIP, 250, PassProduct.DAY, 900, PassProduct.THREE_DAY, 2200,
                PassProduct.SEVEN_DAY, 4000));
        when(priceList.pricesOn(TODAY)).thenReturn(new PriceList.SeasonPrices(Season.HIGH, cents));
    }

    @Test
    void offersListEveryProductAtTodaysSeasonPrice() {
        todayIsHighSeason();
        PassOffersDto offers = service.offers();

        assertThat(offers.season()).isEqualTo(Season.HIGH);
        assertThat(offers.date()).isEqualTo(TODAY);
        assertThat(offers.offers()).extracting(PassOfferDto::product).containsExactly(PassProduct.values());
        assertThat(offers.offers()).filteredOn(offer -> offer.product() == PassProduct.DAY)
                .singleElement().satisfies(offer -> {
                    assertThat(offer.priceCents()).isEqualTo(900);
                    assertThat(offer.days()).isEqualTo(1);
                });
    }

    @Test
    void anApprovedPaymentChargesTodaysPriceAndRecordsThePass() {
        todayIsHighSeason();
        when(payments.charge(any())).thenReturn(PaymentResult.approved("sandbox_1"));
        when(passes.save(any(Pass.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PassDto pass = service.buy(TOURIST, new PurchaseRequest(PassProduct.DAY, "pm_card_visa"));

        ArgumentCaptor<PaymentRequest> charged = ArgumentCaptor.forClass(PaymentRequest.class);
        verify(payments).charge(charged.capture());
        assertThat(charged.getValue().amountCents()).isEqualTo(900);
        assertThat(charged.getValue().currency()).isEqualTo("EUR");
        assertThat(charged.getValue().paymentMethod()).isEqualTo("pm_card_visa");
        assertThat(pass.product()).isEqualTo(PassProduct.DAY);
        assertThat(pass.season()).isEqualTo(Season.HIGH);
        assertThat(pass.priceCents()).isEqualTo(900);
        assertThat(pass.status()).isEqualTo(PassStatus.NOT_STARTED);
        assertThat(pass.validUntil()).isNull();
    }

    @Test
    void aDeclinedPaymentLeavesNoPass() {
        todayIsHighSeason();
        when(payments.charge(any())).thenReturn(PaymentResult.declined("Your card was declined."));

        assertThatThrownBy(() -> service.buy(TOURIST, new PurchaseRequest(PassProduct.DAY, "pm_card_chargeDeclined")))
                .isInstanceOf(PaymentDeclinedException.class)
                .hasMessageContaining("Your card was declined.");
        verify(passes, never()).save(any());
    }

    @Test
    void aFailingProviderLeavesNoPass() {
        todayIsHighSeason();
        when(payments.charge(any())).thenThrow(new IllegalStateException("provider unavailable"));

        assertThatThrownBy(() -> service.buy(TOURIST, new PurchaseRequest(PassProduct.DAY, "pm_card_visa")))
                .isInstanceOf(IllegalStateException.class);
        verify(passes, never()).save(any());
    }

    @Test
    void aTouristListsOnlyTheirPassesWithTheirStatus() {
        Pass day = new Pass(TOURIST, PassProduct.DAY, Season.HIGH, 900, "sandbox_1", NOW.minusSeconds(3600));
        when(passes.findByUserEmailOrderByPurchasedAtDesc(TOURIST)).thenReturn(List.of(day));

        assertThat(service.list(TOURIST)).singleElement()
                .satisfies(dto -> assertThat(dto.status()).isEqualTo(PassStatus.NOT_STARTED));
    }
}
