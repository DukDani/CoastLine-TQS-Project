-- US4.1 (CL-47), BR8: seasons cannot overlap, so every date belongs to exactly one season. V12 let the town festival
-- sit inside summer and gave it precedence; the summers are now split around the festival so no two periods share a
-- day, and the database refuses any period that overlaps another (both ends are inclusive). A date outside every
-- period is still LOW.

UPDATE season_period SET ends_on = '2026-08-13' WHERE name = 'Summer 2026';
UPDATE season_period SET ends_on = '2027-08-12' WHERE name = 'Summer 2027';

INSERT INTO season_period (season, starts_on, ends_on, name) VALUES
    ('HIGH', '2026-08-17', '2026-09-15', 'Summer 2026, after the festival'),
    ('HIGH', '2027-08-16', '2027-09-15', 'Summer 2027, after the festival');

ALTER TABLE season_period
    ADD CONSTRAINT season_period_no_overlap
    EXCLUDE USING gist (daterange(starts_on, ends_on, '[]') WITH &&);
