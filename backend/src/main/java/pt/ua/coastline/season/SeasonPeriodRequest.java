package pt.ua.coastline.season;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** A period of the season calendar as the municipality manager defines it; both days are included (BR8). */
public record SeasonPeriodRequest(
        @Schema(example = "HIGH") @NotNull Season season,
        @Schema(description = "First day, included", example = "2028-06-15") @NotNull LocalDate startsOn,
        @Schema(description = "Last day, included", example = "2028-09-15") @NotNull LocalDate endsOn,
        @Schema(example = "Summer 2028") @NotBlank @Size(max = 100) String name) {
}
