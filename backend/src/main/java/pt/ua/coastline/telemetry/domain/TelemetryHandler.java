package pt.ua.coastline.telemetry.domain;

/** Inbound port: any telemetry adapter (AMQP, MQTT, HTTP...) delivers readings through this interface. */
public interface TelemetryHandler {

    void handle(TelemetryReading reading);
}
