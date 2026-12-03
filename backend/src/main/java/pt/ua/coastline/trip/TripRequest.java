package pt.ua.coastline.trip;

import jakarta.validation.constraints.NotBlank;

public record TripRequest(@NotBlank String vehicleCode) {
}
