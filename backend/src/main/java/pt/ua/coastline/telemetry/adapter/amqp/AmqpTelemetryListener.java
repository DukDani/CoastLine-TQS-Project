package pt.ua.coastline.telemetry.adapter.amqp;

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

    @RabbitListener(queues = "${coastline.telemetry.queue}")
    public void onMessage(TelemetryMessage message) {
        handler.handle(message.toReading());
    }
}
