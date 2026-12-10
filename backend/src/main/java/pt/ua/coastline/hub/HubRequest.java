package pt.ua.coastline.hub;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record HubRequest(
        @Schema(example = "HUB-RIA") @NotBlank @Size(max = 32) String code,
        @Schema(example = "Ria Hub") @NotBlank @Size(max = 100) String name,
        @Schema(example = "40.6412") @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
        @Schema(example = "-8.6510") @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
        @Schema(description = "Parking spaces (BR3)", example = "20") @NotNull @Min(1) Integer capacity) {
}
