package pt.ua.coastline.vehicle;

import jakarta.validation.constraints.NotNull;

public record StatusChangeRequest(@NotNull VehicleStatus status) {
}
