package pt.ua.coastline.zone;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** A new zone and its cap in every season (US4.1). */
public record ZoneRequest(
        @Schema(example = "MARINA") @NotBlank @Size(max = 32) @Pattern(regexp = "[A-Z0-9-]+") String code,
        @Schema(example = "Marina") @NotBlank @Size(max = 100) String name,
        @NotNull @Valid SeasonCaps caps) {
}
