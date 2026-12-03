-- US3.2 (CL-44): bookings and trips. No foreign keys, like vehicle.hub_code: vehicles are referenced by code.
CREATE TABLE booking (
    id           BIGSERIAL PRIMARY KEY,
    vehicle_code VARCHAR(32)              NOT NULL,
    user_email   VARCHAR(254)             NOT NULL,
    starts_at    TIMESTAMP WITH TIME ZONE NOT NULL,
    ends_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    status       VARCHAR(16)              NOT NULL,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    CHECK (ends_at > starts_at)
);
CREATE INDEX idx_booking_vehicle_status ON booking (vehicle_code, status);
CREATE INDEX idx_booking_status_start ON booking (status, starts_at);

CREATE TABLE trip (
    id           BIGSERIAL PRIMARY KEY,
    vehicle_code VARCHAR(32)              NOT NULL,
    user_email   VARCHAR(254)             NOT NULL,
    started_at   TIMESTAMP WITH TIME ZONE NOT NULL,
    ended_at     TIMESTAMP WITH TIME ZONE
);
-- BR9 and "one trip per vehicle" also hold under concurrent requests: the database refuses a second active trip.
CREATE UNIQUE INDEX uq_trip_active_user ON trip (user_email) WHERE ended_at IS NULL;
CREATE UNIQUE INDEX uq_trip_active_vehicle ON trip (vehicle_code) WHERE ended_at IS NULL;
