package pt.ua.coastline.maintenance;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MaintenanceTicketRequest(
        @NotBlank @Size(max = 32) String vehicleCode,
        @NotBlank @Email @Size(max = 254) String technicianEmail,
        @NotBlank @Size(max = 500) String description) {
}
