package pt.ua.coastline.identity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @Schema(example = "ana@example.com") @NotBlank String email,
        @Schema(example = "a-long-secret") @NotBlank String password) {
}
