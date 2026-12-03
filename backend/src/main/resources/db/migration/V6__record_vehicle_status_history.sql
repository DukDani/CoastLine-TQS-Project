CREATE TABLE vehicle_status_history (
    id           BIGSERIAL PRIMARY KEY,
    vehicle_code VARCHAR(32) NOT NULL,
    from_status  VARCHAR(32),
    to_status    VARCHAR(32) NOT NULL,
    event_kind   VARCHAR(24) NOT NULL,
    changed_at   TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_vehicle_status_history_vehicle_time
    ON vehicle_status_history (vehicle_code, changed_at);

-- Establish the first truthful snapshot; reports before this point cannot be reconstructed.
INSERT INTO vehicle_status_history (vehicle_code, from_status, to_status, event_kind, changed_at)
SELECT code, NULL, status, 'SNAPSHOT', CURRENT_TIMESTAMP
FROM vehicle;
