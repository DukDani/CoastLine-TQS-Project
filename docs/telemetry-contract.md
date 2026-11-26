# Fleet telemetry contract

The platform reads fleet telemetry **only** through this interface (assignment §4.4). Any simulator that
honours it can replace ours without changes to business logic. To use a different transport (e.g. MQTT),
write a new adapter under `backend/.../telemetry/adapter/` that calls `TelemetryHandler`.

## Transport

| Item | Value |
|---|---|
| Broker | RabbitMQ (AMQP 0-9-1) |
| Exchange | `fleet.telemetry` (type `topic`, durable) |
| Routing key | `vehicle.<vehicleCode>.telemetry` |
| Backend queue | `coastline.telemetry` (durable), bound with `vehicle.*.telemetry` |
| Content type | `application/json` |

## Message

```json
{
  "vehicleCode": "EB-001",
  "timestamp": "2026-11-17T10:00:00Z",
  "batteryLevel": 87,
  "lockState": "LOCKED",
  "hubCode": "HUB-CENTRO",
  "lat": 40.6405,
  "lon": -8.6538,
  "fault": null
}
```

| Field | Type | Required | Notes |
|---|---|---|---|
| `vehicleCode` | string | yes | Must match a registered vehicle. Unknown codes are logged and ignored |
| `timestamp` | ISO-8601 instant (UTC) | yes | Readings older than the last applied one are ignored |
| `batteryLevel` | integer 0–100 | yes | Values outside the range are clamped |
| `lockState` | `LOCKED` \| `UNLOCKED` | yes | |
| `hubCode` | string \| null | no | `null` while the vehicle is away from a hub; the last known hub is kept |
| `lat`, `lon` | number \| null | no | WGS84 |
| `fault` | string \| null | no | e.g. `BRAKE_FAILURE`, `FLAT_TYRE`, `MOTOR_OVERHEAT`, `LOCK_JAMMED` |

## Business effects (current)

- An `AVAILABLE` vehicle with `batteryLevel` below the threshold (`coastline.telemetry.low-battery-threshold`,
  default 15) or reporting a `fault` becomes `MAINTENANCE`, so it can no longer be booked.
- Vehicles `IN_USE` are not interrupted by low battery.
- An `AVAILABLE` vehicle reporting a non-empty `fault` also becomes `MAINTENANCE`; a vehicle in use remains
  `IN_USE` while telemetry is applied.

## Observability

The backend records the age of each non-future telemetry reading after the `TelemetryHandler` completes the
vehicle-state update as the Micrometer timer `coastline.telemetry.lag` (seconds), with a Prometheus histogram
for percentile queries. It is exposed through the Prometheus actuator endpoint and can be used to evaluate
SLO2. Readings with no timestamp or a future timestamp are excluded from the lag measurement; the contract
requires a timestamp, and future values cannot represent a meaningful lag.
