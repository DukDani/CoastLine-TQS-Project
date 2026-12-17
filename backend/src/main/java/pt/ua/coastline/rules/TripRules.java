package pt.ua.coastline.rules;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** US4.2: the town's maximum trip duration (BR5) and speed limit for roads outside every zone (BR12). One row. */
@Entity
@Table(name = "trip_rules")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TripRules {

    static final short ID = 1;

    @Id
    private Short id;

    @Column(name = "max_trip_minutes", nullable = false)
    private int maxTripMinutes;

    @Column(name = "default_speed_limit_kmh", nullable = false)
    private int defaultSpeedLimitKmh;

    public TripRules(int maxTripMinutes, int defaultSpeedLimitKmh) {
        this.id = ID;
        this.maxTripMinutes = maxTripMinutes;
        this.defaultSpeedLimitKmh = defaultSpeedLimitKmh;
    }

    void change(int maxTripMinutes, int defaultSpeedLimitKmh) {
        this.maxTripMinutes = maxTripMinutes;
        this.defaultSpeedLimitKmh = defaultSpeedLimitKmh;
    }
}
