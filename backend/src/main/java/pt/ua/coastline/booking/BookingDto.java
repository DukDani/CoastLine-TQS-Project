package pt.ua.coastline.booking;

import java.time.Instant;

public record BookingDto(Long id, String vehicleCode, Instant startsAt, Instant endsAt, BookingStatus status) {

    public static BookingDto from(Booking booking) {
        return new BookingDto(booking.getId(), booking.getVehicleCode(), booking.getStartsAt(),
                booking.getEndsAt(), booking.getStatus());
    }
}
