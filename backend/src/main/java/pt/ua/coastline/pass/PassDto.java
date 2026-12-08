package pt.ua.coastline.pass;

import java.time.Instant;
import pt.ua.coastline.season.Season;

public record PassDto(
        Long id,
        PassProduct product,
        Season season,
        int priceCents,
        Instant purchasedAt,
        Instant startedAt,
        Instant validUntil,
        PassStatus status) {

    public static PassDto from(Pass pass, Instant now) {
        return new PassDto(pass.getId(), pass.getProduct(), pass.getSeason(), pass.getPriceCents(),
                pass.getPurchasedAt(), pass.getStartedAt(), pass.getValidUntil(), pass.statusAt(now));
    }
}
