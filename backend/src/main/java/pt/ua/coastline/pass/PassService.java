package pt.ua.coastline.pass;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.coastline.payment.PaymentGateway;
import pt.ua.coastline.payment.PaymentRequest;
import pt.ua.coastline.payment.PaymentResult;

/** US2.1: compare the products at today's prices (BR8) and buy one with a card. */
@Service
@RequiredArgsConstructor
public class PassService {

    static final String CURRENCY = "EUR";

    private final PriceList priceList;
    private final PaymentGateway payments;
    private final PassRepository passes;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PassOffersDto offers() {
        LocalDate today = LocalDate.now(clock);
        PriceList.SeasonPrices prices = priceList.pricesOn(today);
        List<PassOfferDto> offers = Arrays.stream(PassProduct.values())
                .map(product -> new PassOfferDto(product, product.days(), prices.centsOf(product)))
                .toList();
        return new PassOffersDto(today, prices.season(), CURRENCY, offers);
    }

    /**
     * Charges today's price and only then records the pass, so a declined or failed payment leaves nothing behind.
     * The charge is made outside any database transaction, so a slow provider does not hold a connection.
     */
    public PassDto buy(String userEmail, PurchaseRequest request) {
        Instant now = clock.instant();
        PriceList.SeasonPrices prices = priceList.pricesOn(LocalDate.now(clock));
        int cents = prices.centsOf(request.product());

        PaymentResult result = payments.charge(new PaymentRequest(
                userEmail, cents, CURRENCY, "CoastLine " + request.product(), request.paymentMethod()));
        if (!result.approved()) {
            throw new PaymentDeclinedException(result.declineReason());
        }

        Pass pass = passes.save(new Pass(userEmail, request.product(), prices.season(), cents, result.reference(), now,
                request.paymentMethod()));
        return PassDto.from(pass, now);
    }

    @Transactional(readOnly = true)
    public List<PassDto> list(String userEmail) {
        Instant now = clock.instant();
        return passes.findByUserEmailOrderByPurchasedAtDesc(userEmail).stream()
                .map(pass -> PassDto.from(pass, now))
                .toList();
    }
}
