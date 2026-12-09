package pt.ua.coastline.season;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A stretch of the season calendar, both days included (BR8). */
@Entity
@Table(name = "season_period")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SeasonPeriod {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 8)
    private Season season;

    @Column(name = "starts_on", nullable = false)
    private LocalDate startsOn;

    @Column(name = "ends_on", nullable = false)
    private LocalDate endsOn;

    @Column(nullable = false, length = 100)
    private String name;

    public SeasonPeriod(Season season, LocalDate startsOn, LocalDate endsOn, String name) {
        this.season = season;
        this.startsOn = startsOn;
        this.endsOn = endsOn;
        this.name = name;
    }

    /** US4.1: the manager changes the period; the caller has checked that it overlaps no other (BR8). */
    void change(Season season, LocalDate startsOn, LocalDate endsOn, String name) {
        this.season = season;
        this.startsOn = startsOn;
        this.endsOn = endsOn;
        this.name = name;
    }
}
