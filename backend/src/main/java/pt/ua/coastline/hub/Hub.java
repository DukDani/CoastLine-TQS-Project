package pt.ua.coastline.hub;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "hub")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Hub {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    @Column(nullable = false)
    private int capacity;

    /** The zone whose seasonal cap also applies to this hub (BR3); null for a hub outside every zone. */
    @Column(name = "zone_code", length = 32)
    private String zoneCode;

    public Hub(String code, String name, double latitude, double longitude, int capacity) {
        this.code = code;
        this.name = name;
        this.latitude = latitude;
        this.longitude = longitude;
        this.capacity = capacity;
    }

    public Hub(String code, String name, double latitude, double longitude, int capacity, String zoneCode) {
        this(code, name, latitude, longitude, capacity);
        this.zoneCode = zoneCode;
    }

    /** US4.1: the zone whose cap applies to this hub from now on, or null for none (BR3). */
    void moveToZone(String zoneCode) {
        this.zoneCode = zoneCode;
    }
}
