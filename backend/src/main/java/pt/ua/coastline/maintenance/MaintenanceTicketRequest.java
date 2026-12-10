package pt.ua.coastline.maintenance;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MaintenanceTicketRequest(
        @Schema(description = "Code of the vehicle to repair", example = "EB-001") @NotBlank @Size(max = 32) String vehicleCode,
        @Schema(description = "Email of a TECHNICIAN account", example = "tecnico@example.com")
        @NotBlank @Email @Size(max = 254) String technicianEmail,
        @Schema(description = "What is wrong", example = "Rear brake does not hold") @NotBlank @Size(max = 500) String description) {
}
