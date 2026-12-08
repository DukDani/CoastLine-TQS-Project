-- US2.1 (CL-41): what tourists bought. A row exists only once its payment succeeded, so a failed payment leaves no
-- pass. started_at is the first unlock and valid_until the last moment it can be used (BR6); both stay empty until
-- that unlock. The season and price are kept as they were when bought (BR8).
CREATE TABLE pass (
    id                BIGSERIAL PRIMARY KEY,
    user_email        VARCHAR(254)             NOT NULL,
    product           VARCHAR(16)              NOT NULL CHECK (product IN ('SINGLE_TRIP', 'DAY', 'THREE_DAY', 'SEVEN_DAY')),
    season            VARCHAR(8)               NOT NULL CHECK (season IN ('LOW', 'MID', 'HIGH', 'EVENT')),
    price_cents       INTEGER                  NOT NULL CHECK (price_cents > 0),
    payment_reference VARCHAR(64)              NOT NULL,
    purchased_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    started_at        TIMESTAMP WITH TIME ZONE,
    valid_until       TIMESTAMP WITH TIME ZONE
);
CREATE INDEX idx_pass_user ON pass (user_email, purchased_at);
