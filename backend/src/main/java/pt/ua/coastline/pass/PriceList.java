package pt.ua.coastline.pass;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.coastline.season.Season;
import pt.ua.coastline.season.SeasonCalendar;

/** BR8: what each product costs on a date, following that date's season. */
@Service
@RequiredArgsConstructor
public class PriceList {

    private final SeasonCalendar calendar;
    private final PassPriceRepository prices;

    /** Every product's price in the season of the date, in euro cents. */
    @Transactional(readOnly = true)
    public SeasonPrices pricesOn(LocalDate date) {
        Season season = calendar.seasonOn(date);
        Map<PassProduct, Integer> cents = new EnumMap<>(PassProduct.class);
        prices.findByKeySeason(season).forEach(price -> cents.put(price.getProduct(), price.getPriceCents()));
        for (PassProduct product : PassProduct.values()) {
            if (!cents.containsKey(product)) {
                throw new IllegalStateException("No " + season + " price for " + product);
            }
        }
        return new SeasonPrices(season, cents);
    }

    /** The season and the price of every product in it. */
    public record SeasonPrices(Season season, Map<PassProduct, Integer> centsByProduct) {

        public int centsOf(PassProduct product) {
            return centsByProduct.get(product);
        }
    }
}
