package pt.ua.coastline.rules;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** The town's new maximum trip duration (BR5) and speed limit for other roads (BR12). */
public record TripRulesRequest(
        @Schema(example = "120") @NotNull @Min(30) @Max(480) Integer maxTripDurationMinutes,
        @Schema(example = "25") @NotNull @Min(5) @Max(25) Integer defaultSpeedLimitKmh) {
}
