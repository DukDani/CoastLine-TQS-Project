package pt.ua.coastline.trip;

import java.time.Instant;

public record TripDto(Long id, String vehicleCode, Instant startedAt, Instant endedAt) {

    public TripDto(Long id, String vehicleCode, Instant startedAt) {
        this(id, vehicleCode, startedAt, null);
    }

    public static TripDto from(Trip trip) {
        return new TripDto(trip.getId(), trip.getVehicleCode(), trip.getStartedAt(), trip.getEndedAt());
    }
}
