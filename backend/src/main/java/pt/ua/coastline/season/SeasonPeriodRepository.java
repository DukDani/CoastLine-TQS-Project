package pt.ua.coastline.season;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SeasonPeriodRepository extends JpaRepository<SeasonPeriod, Long> {

    /** Periods that contain the date; both ends are included (BR8 boundaries are inclusive). */
    @Query("select p from SeasonPeriod p where p.startsOn <= :date and p.endsOn >= :date")
    List<SeasonPeriod> findCovering(@Param("date") LocalDate date);

    /** Periods that share at least one day with the given one, both ends included. */
    @Query("select p from SeasonPeriod p where p.startsOn <= :endsOn and p.endsOn >= :startsOn order by p.startsOn")
    List<SeasonPeriod> findOverlapping(@Param("startsOn") LocalDate startsOn, @Param("endsOn") LocalDate endsOn);

    List<SeasonPeriod> findAllByOrderByStartsOnAsc();
}
