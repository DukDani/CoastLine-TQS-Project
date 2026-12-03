package pt.ua.coastline.booking;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "booking")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Booking {

    /** BR11: an unstarted booking expires this long after its start time. */
    public static final Duration EXPIRY_AFTER_START = Duration.ofMinutes(15);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "vehicle_code", nullable = false, length = 32)
    private String vehicleCode;

    @Column(name = "user_email", nullable = false, length = 254)
    private String userEmail;

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Column(name = "ends_at", nullable = false)
    private Instant endsAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private BookingStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public Booking(String vehicleCode, String userEmail, Instant startsAt, Instant endsAt) {
        this.vehicleCode = vehicleCode;
        this.userEmail = userEmail;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.status = BookingStatus.BOOKED;
        this.createdAt = Instant.now();
    }

    /** The first moment at which the booking is expired (BR11). */
    public Instant expiresAt() {
        return startsAt.plus(EXPIRY_AFTER_START);
    }

    /** The tourist may unlock from the start time until the booking expires. */
    public boolean isUnlockableAt(Instant now) {
        return status == BookingStatus.BOOKED && !now.isBefore(startsAt) && now.isBefore(expiresAt());
    }

    void markUnlocked() {
        this.status = BookingStatus.UNLOCKED;
    }

    void markExpired() {
        this.status = BookingStatus.EXPIRED;
    }
}
