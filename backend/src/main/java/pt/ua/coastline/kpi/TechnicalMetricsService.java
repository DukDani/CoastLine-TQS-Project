package pt.ua.coastline.kpi;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.distribution.ValueAtPercentile;
import java.time.Instant;
import java.util.Collection;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class TechnicalMetricsService {

    private final MeterRegistry registry;
    private final int apiP95TargetMillis;
    private final int http5xxRateTargetPercent;
    private final int telemetryLagP95TargetSeconds;

    public TechnicalMetricsService(
            MeterRegistry registry,
            @Value("${coastline.slo.booking-p95-target-ms:500}") int apiP95TargetMillis,
            @Value("${coastline.slo.booking-error-rate-target-percent:1}") int http5xxRateTargetPercent,
            @Value("${coastline.slo.telemetry-lag-p95-target-seconds:5}") int telemetryLagP95TargetSeconds) {
        this.registry = registry;
        this.apiP95TargetMillis = apiP95TargetMillis;
        this.http5xxRateTargetPercent = http5xxRateTargetPercent;
        this.telemetryLagP95TargetSeconds = telemetryLagP95TargetSeconds;
    }

    public TechnicalMetricsDto metrics() {
        Collection<Timer> apiTimers = registry.find("http.server.requests").timers();
        long apiRequests = 0;
        long serverErrors = 0;
        double apiP95Millis = 0;
        boolean hasApiSamples = false;

        if (apiTimers != null) {
            for (Timer timer : apiTimers) {
                Meter.Id id = timer.getId();
                String uri = id.getTag("uri");
                String method = id.getTag("method");
                if (!"/api/bookings".equals(uri) || !"POST".equals(method)) {
                    continue;
                }
                String status = id.getTag("status");
                if (status != null && status.startsWith("4")) {
                    continue;
                }
                apiRequests += timer.count();
                if (status != null && status.startsWith("5")) {
                    serverErrors += timer.count();
                }
                Double routeP95 = percentile(timer, TimeUnit.MILLISECONDS);
                if (routeP95 != null) {
                    apiP95Millis = Math.max(apiP95Millis, routeP95);
                    hasApiSamples = true;
                }
            }
        }

        Timer telemetryTimer = registry.find("coastline.telemetry.lag").timer();
        long telemetrySampleCount = telemetryTimer == null ? 0 : telemetryTimer.count();
        Double telemetryP95Seconds = telemetryTimer == null
                ? null
                : percentile(telemetryTimer, TimeUnit.SECONDS);

        Double errorRatePercent = apiRequests == 0 ? null : serverErrors * 100.0 / apiRequests;
        return new TechnicalMetricsDto(
                hasApiSamples ? apiP95Millis : null,
                apiRequests,
                apiP95TargetMillis,
                errorRatePercent,
                http5xxRateTargetPercent,
                telemetryP95Seconds,
                telemetrySampleCount,
                telemetryLagP95TargetSeconds,
                Instant.now());
    }

    private static Double percentile(Timer timer, TimeUnit unit) {
        for (ValueAtPercentile percentile : timer.takeSnapshot().percentileValues()) {
            if (percentile.percentile() >= 0.95) {
                return percentile.value(unit);
            }
        }
        return null;
    }
}
