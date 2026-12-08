-- CL-51 / US6.1: tickets keep the SLA decision and deadline made at opening time.
CREATE TABLE maintenance_ticket (
    id               BIGSERIAL PRIMARY KEY,
    vehicle_code     VARCHAR(32)              NOT NULL,
    description      VARCHAR(500)             NOT NULL,
    opened_by        VARCHAR(254)             NOT NULL,
    technician_email VARCHAR(254)             NOT NULL,
    sla_season       VARCHAR(16)              NOT NULL,
    sla_hours        INTEGER                  NOT NULL CHECK (sla_hours IN (4, 24)),
    opened_at        TIMESTAMP WITH TIME ZONE NOT NULL,
    deadline_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    status           VARCHAR(16)              NOT NULL,
    CHECK (deadline_at > opened_at)
);

CREATE INDEX idx_maintenance_ticket_deadline ON maintenance_ticket (deadline_at, id);
CREATE INDEX idx_maintenance_ticket_vehicle ON maintenance_ticket (vehicle_code, status);
