package pt.ua.coastline.kpi;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.assertj.core.data.Offset;

class TechnicalMetricsServiceTest {

    private SimpleMeterRegistry registry;
    private TechnicalMetricsService service;

    @BeforeEach
    void setUp() {
        registry = new SimpleMeterRegistry();
        service = new TechnicalMetricsService(registry, 500, 1, 5);
    }

    @AfterEach
    void tearDown() {
        registry.close();
    }

    @Test
    void aggregatesBookingLatencyAndServerErrorRateAndTelemetryLag() {
        recordHttp("/api/bookings", "POST", "201", 200);
        recordHttp("/api/bookings", "POST", "500", 400);
        recordHttp("/api/bookings", "POST", "404", 50);
        recordHttp("/api/vehicles", "GET", "500", 800);
        Timer.builder("coastline.telemetry.lag")
                .publishPercentiles(0.95)
                .register(registry)
                .record(250, TimeUnit.MILLISECONDS);

        TechnicalMetricsDto metrics = service.metrics();

        assertThat(metrics.apiRequestCount()).isEqualTo(2);
        assertThat(metrics.apiP95Millis()).isCloseTo(400.0, Offset.offset(20.0));
        assertThat(metrics.http5xxRatePercent()).isEqualTo(50.0);
        assertThat(metrics.telemetrySampleCount()).isEqualTo(1);
        assertThat(metrics.telemetryLagP95Seconds()).isCloseTo(0.25, Offset.offset(0.02));
        assertThat(metrics.apiP95TargetMillis()).isEqualTo(500);
        assertThat(metrics.http5xxRateTargetPercent()).isEqualTo(1);
        assertThat(metrics.telemetryLagP95TargetSeconds()).isEqualTo(5);
        assertThat(metrics.measuredAt()).isBeforeOrEqualTo(Instant.now());
    }

    @Test
    void leavesUnavailableMetricsNullWhenNoMatchingRequestsOrTelemetryExist() {
        recordHttp("/api/vehicles", "GET", "200", 100);

        TechnicalMetricsDto metrics = service.metrics();

        assertThat(metrics.apiRequestCount()).isZero();
        assertThat(metrics.apiP95Millis()).isNull();
        assertThat(metrics.http5xxRatePercent()).isNull();
        assertThat(metrics.telemetrySampleCount()).isZero();
        assertThat(metrics.telemetryLagP95Seconds()).isNull();
    }

    @Test
    void leavesP95NullWhenTheTimerHasNoPublishedPercentiles() {
        Timer.builder("http.server.requests")
                .tags("uri", "/api/bookings", "method", "POST", "status", "201")
                .register(registry)
                .record(100, TimeUnit.MILLISECONDS);

        TechnicalMetricsDto metrics = service.metrics();

        assertThat(metrics.apiRequestCount()).isEqualTo(1);
        assertThat(metrics.apiP95Millis()).isNull();
        assertThat(metrics.http5xxRatePercent()).isEqualTo(0.0);
    }

    private void recordHttp(String uri, String method, String status, long durationMillis) {
        Timer.builder("http.server.requests")
                .tags("uri", uri, "method", method, "status", status)
                .publishPercentiles(0.95)
                .register(registry)
                .record(durationMillis, TimeUnit.MILLISECONDS);
    }
}
