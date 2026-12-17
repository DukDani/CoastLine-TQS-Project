-- US2.2 (CL-42). Numbered after CL-48's V17, which is still open; merge that first or renumber this one.
-- BR7: a pass keeps the card it was bought with, so its first unlock can hold the deposit on that card. Passes bought
-- before this have none and get no deposit.
ALTER TABLE pass ADD COLUMN payment_method VARCHAR(255);

-- BR5: a trip started from a booking may run until the booking ends, if that comes before the maximum duration.
ALTER TABLE trip ADD COLUMN booked_until TIMESTAMP WITH TIME ZONE;

-- BR7: one deposit per pass, held at its first unlock. When the pass ends it is RELEASED whole, or CAPTURED when
-- unpaid overtime was taken from it (the provider frees the rest).
CREATE TABLE deposit (
    id             BIGSERIAL PRIMARY KEY,
    pass_id        BIGINT                   NOT NULL UNIQUE REFERENCES pass (id) ON DELETE CASCADE,
    user_email     VARCHAR(254)             NOT NULL,
    amount_cents   INTEGER                  NOT NULL CHECK (amount_cents > 0),
    hold_reference VARCHAR(64)              NOT NULL,
    status         VARCHAR(8)               NOT NULL CHECK (status IN ('HELD', 'RELEASED', 'CAPTURED')),
    captured_cents INTEGER                  NOT NULL DEFAULT 0 CHECK (captured_cents BETWEEN 0 AND amount_cents),
    held_at        TIMESTAMP WITH TIME ZONE NOT NULL,
    settled_at     TIMESTAMP WITH TIME ZONE
);
CREATE INDEX idx_deposit_user ON deposit (user_email);
CREATE INDEX idx_deposit_held ON deposit (status) WHERE status = 'HELD';

-- BR5: the overtime of a trip, charged to the pass's card when the trip ends. A declined charge stays UNPAID until
-- the pass's deposit is settled. pass_id has no foreign key, like trip.pass_id.
CREATE TABLE overtime_charge (
    id                BIGSERIAL PRIMARY KEY,
    trip_id           BIGINT                   NOT NULL UNIQUE REFERENCES trip (id) ON DELETE CASCADE,
    pass_id           BIGINT,
    user_email        VARCHAR(254)             NOT NULL,
    minutes           INTEGER                  NOT NULL CHECK (minutes > 0),
    amount_cents      INTEGER                  NOT NULL CHECK (amount_cents > 0),
    status            VARCHAR(8)               NOT NULL CHECK (status IN ('PAID', 'UNPAID')),
    payment_reference VARCHAR(64),
    charged_at        TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_overtime_charge_user ON overtime_charge (user_email);
CREATE INDEX idx_overtime_charge_unpaid ON overtime_charge (pass_id) WHERE status = 'UNPAID';
