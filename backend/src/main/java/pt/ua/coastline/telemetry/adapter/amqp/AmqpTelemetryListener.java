package pt.ua.coastline.telemetry.adapter.amqp;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import pt.ua.coastline.telemetry.domain.TelemetryHandler;

/**
 * AMQP adapter: the only class that knows telemetry arrives through RabbitMQ.
 * Swapping the simulator/transport means replacing this package, not the domain.
 */
@Component
@RequiredArgsConstructor
public class AmqpTelemetryListener {

    private final TelemetryHandler handler;
    private final MeterRegistry meterRegistry;

    @RabbitListener(queues = "${coastline.telemetry.queue}")
    public void onMessage(TelemetryMessage message) {
        handler.handle(message.toReading());
        recordLag(message.timestamp(), Instant.now());
    }

    private void recordLag(Instant timestamp, Instant completedAt) {
        if (timestamp == null) {
            return;
        }
        long lagNanos = Duration.between(timestamp, completedAt).toNanos();
        if (lagNanos >= 0) {
            Timer.builder("coastline.telemetry.lag")
                    .description("Time between a telemetry reading timestamp and its receipt by the backend")
                    .register(meterRegistry)
                    .record(lagNanos, TimeUnit.NANOSECONDS);
        }
    }
}
