-- CL-52 / US6.2: old ticket rows may have a NULL breach result from the first V10 migration.
UPDATE maintenance_ticket
SET sla_breached = FALSE
WHERE sla_breached IS NULL;

ALTER TABLE maintenance_ticket
    ALTER COLUMN sla_breached SET DEFAULT FALSE,
    ALTER COLUMN sla_breached SET NOT NULL;
