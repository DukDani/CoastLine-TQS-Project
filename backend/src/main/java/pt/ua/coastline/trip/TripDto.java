package pt.ua.coastline.trip;

import java.time.Instant;

public record TripDto(Long id, String vehicleCode, Instant startedAt) {

    public static TripDto from(Trip trip) {
        return new TripDto(trip.getId(), trip.getVehicleCode(), trip.getStartedAt());
    }
}
