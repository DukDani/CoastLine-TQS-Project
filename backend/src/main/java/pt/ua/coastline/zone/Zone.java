package pt.ua.coastline.zone;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** An area of town, such as the beach or the old town, whose parked vehicles are capped per season (US4.1, BR3). */
@Entity
@Table(name = "zone")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Zone {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    /** Its own speed limit in km/h (BR12); empty when the zone follows the limit for other roads (US4.2). */
    @Column(name = "speed_limit_kmh")
    private Integer speedLimitKmh;

    public Zone(String code, String name) {
        this.code = code;
        this.name = name;
    }

    void changeSpeedLimit(Integer speedLimitKmh) {
        this.speedLimitKmh = speedLimitKmh;
    }

    void rename(String name) {
        this.name = name;
    }
}
