package pt.ua.coastline.zone;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** A zone's new name and caps (US4.1); its code does not change. */
public record ZoneChangeRequest(
        @Schema(example = "Beach") @NotBlank @Size(max = 100) String name,
        @NotNull @Valid SeasonCaps caps) {
}
