package pt.ua.coastline.season;

import java.time.LocalDate;

public record SeasonPeriodDto(Long id, Season season, LocalDate startsOn, LocalDate endsOn, String name) {

    static SeasonPeriodDto from(SeasonPeriod period) {
        return new SeasonPeriodDto(
                period.getId(), period.getSeason(), period.getStartsOn(), period.getEndsOn(), period.getName());
    }
}
