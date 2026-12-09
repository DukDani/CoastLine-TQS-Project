package pt.ua.coastline.vehicle;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record VehicleRegistrationRequest(
        @Schema(example = "EB-101") @NotBlank @Size(max = 32) String code,
        @NotNull VehicleType type,
        @Schema(description = "Code of an existing hub", example = "HUB-CENTRO") @NotBlank @Size(max = 32) String hubCode) {
}
