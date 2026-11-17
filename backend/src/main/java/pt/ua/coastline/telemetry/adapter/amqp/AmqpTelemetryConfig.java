package pt.ua.coastline.telemetry.adapter.amqp;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AmqpTelemetryConfig {

    @Bean
    TopicExchange telemetryExchange(@Value("${coastline.telemetry.exchange}") String exchange) {
        return new TopicExchange(exchange, true, false);
    }

    @Bean
    Queue telemetryQueue(@Value("${coastline.telemetry.queue}") String queue) {
        return QueueBuilder.durable(queue).build();
    }

    @Bean
    Binding telemetryBinding(
            Queue telemetryQueue,
            TopicExchange telemetryExchange,
            @Value("${coastline.telemetry.routing-key}") String routingKey) {
        return BindingBuilder.bind(telemetryQueue).to(telemetryExchange).with(routingKey);
    }

    @Bean
    MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
