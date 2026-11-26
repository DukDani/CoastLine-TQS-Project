package pt.ua.coastline.telemetry.adapter.amqp;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import pt.ua.coastline.telemetry.domain.TelemetryHandler;

class AmqpTelemetryListenerTest {

    @Test
    void recordsLagAfterTheTelemetryHandlerCompletes() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        AtomicBoolean handlerCompleted = new AtomicBoolean();
        TelemetryHandler handler = reading -> {
            assertThat(registry.find("coastline.telemetry.lag").timer()).isNull();
            handlerCompleted.set(true);
        };
        AmqpTelemetryListener listener = new AmqpTelemetryListener(handler, registry);

        listener.onMessage(new TelemetryMessage(
                "EB-001", Instant.now().minusSeconds(1), 80, "LOCKED", "HUB-CENTRO", 40.64, -8.65, null));

        assertThat(handlerCompleted).isTrue();
        assertThat(registry.get("coastline.telemetry.lag").timer().count()).isEqualTo(1);
        assertThat(registry.get("coastline.telemetry.lag").timer().totalTime(TimeUnit.SECONDS)).isPositive();
    }

    @Test
    void excludesMissingAndFutureTimestampsFromLag() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        AmqpTelemetryListener listener = new AmqpTelemetryListener(reading -> {}, registry);

        listener.onMessage(new TelemetryMessage("EB-001", null, 80, "LOCKED", "HUB-CENTRO", null, null, null));
        listener.onMessage(new TelemetryMessage(
                "EB-001", Instant.now().plusSeconds(3600), 80, "LOCKED", "HUB-CENTRO", null, null, null));

        assertThat(registry.find("coastline.telemetry.lag").timer()).isNull();
    }
}
