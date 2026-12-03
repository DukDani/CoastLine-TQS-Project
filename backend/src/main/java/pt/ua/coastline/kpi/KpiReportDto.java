package pt.ua.coastline.kpi;

import java.time.Instant;
import java.time.LocalDate;

public record KpiReportDto(
        LocalDate from,
        LocalDate to,
        KpiSeason season,
        Double utilizationPercent,
        Double availabilityPercent,
        int availabilityTargetPercent,
        Double tripsPerDay,
        Double averageRepairHours,
        boolean historyComplete,
        Instant historyAvailableFrom,
        TechnicalMetricsDto technicalMetrics) {}
