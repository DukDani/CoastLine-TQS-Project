-- US4.2 (CL-48): town rules the municipality manager sets. BR12: every zone has a speed limit; a zone without its own
-- limit (NULL) follows the limit for other roads. BR5: the maximum trip duration, after which overtime is charged.
-- 25 km/h is the legal top speed of shared e-bikes and e-scooters, so limits stay within 5 to 25 km/h.

ALTER TABLE zone ADD COLUMN speed_limit_kmh INTEGER CHECK (speed_limit_kmh BETWEEN 5 AND 25);

-- One row only: the rules that apply to the whole town.
CREATE TABLE trip_rules (
    id                      SMALLINT PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    max_trip_minutes        INTEGER NOT NULL CHECK (max_trip_minutes BETWEEN 30 AND 480),
    default_speed_limit_kmh INTEGER NOT NULL CHECK (default_speed_limit_kmh BETWEEN 5 AND 25)
);

-- Scenario S4 and the story's example: promenade (the beach zone) 15 km/h, old town 10 km/h, other roads 25 km/h;
-- trips may last 120 minutes (BR5).
INSERT INTO trip_rules (id, max_trip_minutes, default_speed_limit_kmh) VALUES (1, 120, 25);

-- BR5: a trip keeps the maximum in force when it ended, so a later change never alters its overtime. Trips that
-- ended before this column existed have none and use the current maximum.
ALTER TABLE trip ADD COLUMN max_trip_minutes INTEGER;
UPDATE zone SET speed_limit_kmh = 10 WHERE code = 'OLD-TOWN';
UPDATE zone SET speed_limit_kmh = 15 WHERE code = 'BEACH';
