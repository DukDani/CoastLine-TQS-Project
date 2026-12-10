package pt.ua.coastline.trip;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record TripRequest(@Schema(example = "EB-001") @NotBlank String vehicleCode) {
}
