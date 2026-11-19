CREATE TABLE vehicle (
    id                BIGSERIAL PRIMARY KEY,
    code              VARCHAR(32)  NOT NULL UNIQUE,
    type              VARCHAR(32)  NOT NULL,
    status            VARCHAR(32)  NOT NULL,
    battery_level     INTEGER      NOT NULL DEFAULT 100 CHECK (battery_level BETWEEN 0 AND 100),
    locked            BOOLEAN      NOT NULL DEFAULT TRUE,
    hub_code          VARCHAR(32),
    latitude          DOUBLE PRECISION,
    longitude         DOUBLE PRECISION,
    last_telemetry_at TIMESTAMP WITH TIME ZONE
);

CREATE INDEX idx_vehicle_status ON vehicle (status);
CREATE INDEX idx_vehicle_hub ON vehicle (hub_code);
