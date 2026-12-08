-- CL-52 / US6.2: record when a repair was closed and whether its deadline was missed.
ALTER TABLE maintenance_ticket
    ADD COLUMN closed_at TIMESTAMP WITH TIME ZONE,
    ADD COLUMN sla_breached BOOLEAN;

-- Historical CLOSED rows predate closure timestamps, so their breach status is unknown.
UPDATE maintenance_ticket
SET sla_breached = FALSE
WHERE status = 'OPEN';
