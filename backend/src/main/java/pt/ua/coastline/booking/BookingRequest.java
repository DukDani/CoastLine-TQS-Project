package pt.ua.coastline.booking;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record BookingRequest(@Schema(example = "EB-001") @NotBlank String vehicleCode,
        @Schema(description = "Must be in the future", example = "2026-07-15T09:00:00Z") @NotNull Instant startsAt,
        @Schema(description = "Must be after startsAt", example = "2026-07-15T11:00:00Z") @NotNull Instant endsAt) {
}
