package pt.ua.coastline.booking;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record BookingRequest(@NotBlank String vehicleCode, @NotNull Instant startsAt, @NotNull Instant endsAt) {
}
