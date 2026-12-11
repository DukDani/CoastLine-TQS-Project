package pt.ua.coastline.zone;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** A zone's own speed limit (BR12); empty to make the zone follow the limit for other roads. */
public record SpeedLimitRequest(@Schema(example = "15") @Min(5) @Max(25) Integer speedLimitKmh) {
}
