package pt.ua.coastline.pass;

/** One product with today's price, so a tourist can compare them (US2.1). */
public record PassOfferDto(PassProduct product, int days, int priceCents) {
}
