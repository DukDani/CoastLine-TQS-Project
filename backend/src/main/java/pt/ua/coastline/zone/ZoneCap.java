package pt.ua.coastline.zone;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.io.Serializable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import pt.ua.coastline.season.Season;

/** The most vehicles that may be parked in one zone in one season (US4.1, BR3). */
@Entity
@Table(name = "zone_cap")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ZoneCap {

    @EmbeddedId
    private Key key;

    @Column(name = "max_vehicles", nullable = false)
    private int maxVehicles;

    public ZoneCap(String zoneCode, Season season, int maxVehicles) {
        this.key = new Key(zoneCode, season);
        this.maxVehicles = maxVehicles;
    }

    /** US4.1: the manager sets a new cap. Vehicles already parked over it stay; new arrivals are refused (BR3). */
    void change(int maxVehicles) {
        this.maxVehicles = maxVehicles;
    }

    public String getZoneCode() {
        return key.zoneCode;
    }

    public Season getSeason() {
        return key.season;
    }

    @Embeddable
    @Getter
    @EqualsAndHashCode
    @NoArgsConstructor(access = AccessLevel.PROTECTED)
    @AllArgsConstructor
    public static class Key implements Serializable {

        @Column(name = "zone_code", nullable = false, length = 32)
        private String zoneCode;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 8)
        private Season season;
    }
}
