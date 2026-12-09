-- US4.1 (CL-47), BR3: a zone groups hubs, and the municipality caps how many vehicles may be parked in each zone in
-- each season (BR8: the cap follows today's season). A hub outside every zone has only its own capacity.

CREATE TABLE zone (
    id   BIGSERIAL PRIMARY KEY,
    code VARCHAR(32)  NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL
);

-- One cap per zone and season; every zone has all four (see ZoneCaps).
CREATE TABLE zone_cap (
    zone_code    VARCHAR(32) NOT NULL REFERENCES zone (code) ON UPDATE CASCADE ON DELETE CASCADE,
    season       VARCHAR(8)  NOT NULL CHECK (season IN ('LOW', 'MID', 'HIGH', 'EVENT')),
    max_vehicles INTEGER     NOT NULL CHECK (max_vehicles > 0),
    PRIMARY KEY (zone_code, season)
);

ALTER TABLE hub ADD COLUMN zone_code VARCHAR(32) REFERENCES zone (code) ON UPDATE CASCADE;
CREATE INDEX idx_hub_zone_code ON hub (zone_code);

-- Synthetic starting point from scenario S4: the beach zone goes from 30 to 60 vehicles in high season, the old town
-- stays at 25 all year.
INSERT INTO zone (code, name) VALUES
    ('BEACH',    'Beach'),
    ('OLD-TOWN', 'Old town');

INSERT INTO zone_cap (zone_code, season, max_vehicles) VALUES
    ('BEACH', 'LOW', 30), ('BEACH', 'MID', 40), ('BEACH', 'HIGH', 60), ('BEACH', 'EVENT', 60),
    ('OLD-TOWN', 'LOW', 25), ('OLD-TOWN', 'MID', 25), ('OLD-TOWN', 'HIGH', 25), ('OLD-TOWN', 'EVENT', 25);

UPDATE hub SET zone_code = 'BEACH' WHERE code = 'HUB-PRAIA';
UPDATE hub SET zone_code = 'OLD-TOWN' WHERE code = 'HUB-CENTRO';
