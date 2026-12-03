package pt.ua.coastline.kpi;

import java.time.Instant;

/** Technical observations and the committed SLO targets shown to the municipality. */
public record TechnicalMetricsDto(
        Double apiP95Millis,
        long apiRequestCount,
        int apiP95TargetMillis,
        Double http5xxRatePercent,
        int http5xxRateTargetPercent,
        Double telemetryLagP95Seconds,
        long telemetrySampleCount,
        int telemetryLagP95TargetSeconds,
        Instant measuredAt) {}
