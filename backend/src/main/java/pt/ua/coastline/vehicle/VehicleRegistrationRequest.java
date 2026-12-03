package pt.ua.coastline.vehicle;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record VehicleRegistrationRequest(
        @NotBlank @Size(max = 32) String code,
        @NotNull VehicleType type,
        @NotBlank @Size(max = 32) String hubCode) {
}
