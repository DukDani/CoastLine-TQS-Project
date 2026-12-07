package pt.ua.coastline.identity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Password length: at least 8, at most 72 (BCrypt ignores anything past 72 bytes). */
public record SignUpRequest(
        @Schema(example = "ana@example.com") @NotBlank @Email @Size(max = 254) String email,
        @Schema(description = "8 to 72 characters", example = "a-long-secret") @NotBlank @Size(min = 8, max = 72) String password,
        @Schema(description = "At least 16 years ago on the day of sign-up (BR1)", example = "1990-05-20") @NotNull @Past LocalDate birthDate) {
}
