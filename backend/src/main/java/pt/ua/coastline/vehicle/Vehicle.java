package pt.ua.coastline.vehicle;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "vehicle")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private VehicleType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private VehicleStatus status;

    @Column(name = "battery_level", nullable = false)
    private int batteryLevel;

    @Column(nullable = false)
    private boolean locked;

    @Column(name = "hub_code", length = 32)
    private String hubCode;

    private Double latitude;

    private Double longitude;

    @Column(name = "last_telemetry_at")
    private Instant lastTelemetryAt;

    @Column(columnDefinition = "text")
    private String fault;

    public Vehicle(String code, VehicleType type, String hubCode) {
        this.code = code;
        this.type = type;
        this.hubCode = hubCode;
        this.status = VehicleStatus.AVAILABLE;
        this.batteryLevel = 100;
        this.locked = true;
    }
}
