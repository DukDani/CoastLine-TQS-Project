package pt.ua.coastline.trip;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A tourist riding a vehicle. It is active while {@code endedAt} is empty (ending it is US3.3). */
@Entity
@Table(name = "trip")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Trip {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "vehicle_code", nullable = false, length = 32)
    private String vehicleCode;

    @Column(name = "user_email", nullable = false, length = 254)
    private String userEmail;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    /** The pass the unlock used (US2.1); empty for trips from before passes existed. */
    @Column(name = "pass_id")
    private Long passId;

    /** The maximum trip duration in force when the trip ended (BR5, US4.2); empty while it runs. */
    @Column(name = "max_trip_minutes")
    private Integer maxTripMinutes;

    public Trip(String vehicleCode, String userEmail, Instant startedAt) {
        this(vehicleCode, userEmail, startedAt, null);
    }

    /** The end of the booking the trip was started from (BR5: overtime starts there if it is sooner). */
    @Column(name = "booked_until")
    private Instant bookedUntil;

    public Trip(String vehicleCode, String userEmail, Instant startedAt, Long passId) {
        this(vehicleCode, userEmail, startedAt, passId, null);
    }

    public Trip(String vehicleCode, String userEmail, Instant startedAt, Long passId, Instant bookedUntil) {
        this.vehicleCode = vehicleCode;
        this.userEmail = userEmail;
        this.startedAt = startedAt;
        this.passId = passId;
        this.bookedUntil = bookedUntil;
    }

    /** Ends the trip and keeps the maximum duration in force now, so its overtime never changes later (BR5). */
    public void finish(Instant endedAt, int maxTripMinutes) {
        finish(endedAt);
        this.maxTripMinutes = maxTripMinutes;
    }

    public void finish(Instant endedAt) {
        if (this.endedAt != null) {
            throw new IllegalStateException("Trip " + id + " has already ended");
        }
        this.endedAt = endedAt;
    }
}
