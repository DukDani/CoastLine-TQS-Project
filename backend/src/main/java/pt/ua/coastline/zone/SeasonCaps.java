package pt.ua.coastline.zone;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.Collection;
import pt.ua.coastline.season.Season;

/** A zone's vehicle cap in each of the four seasons (US4.1, BR3); every season must have one. */
public record SeasonCaps(
        @Schema(example = "30") @NotNull @Min(1) Integer low,
        @Schema(example = "40") @NotNull @Min(1) Integer mid,
        @Schema(example = "60") @NotNull @Min(1) Integer high,
        @Schema(example = "60") @NotNull @Min(1) Integer event) {

    public int of(Season season) {
        return switch (season) {
            case LOW -> low;
            case MID -> mid;
            case HIGH -> high;
            case EVENT -> event;
        };
    }

    static SeasonCaps from(Collection<ZoneCap> caps) {
        Integer[] bySeason = new Integer[Season.values().length];
        caps.forEach(cap -> bySeason[cap.getSeason().ordinal()] = cap.getMaxVehicles());
        return new SeasonCaps(bySeason[Season.LOW.ordinal()], bySeason[Season.MID.ordinal()],
                bySeason[Season.HIGH.ordinal()], bySeason[Season.EVENT.ordinal()]);
    }
}
