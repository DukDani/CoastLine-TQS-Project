-- Synthetic seed data (fictional hubs). Codes must match the simulator's `sim.vehicles`.
INSERT INTO vehicle (code, type, status, battery_level, locked, hub_code) VALUES
    ('EB-001', 'E_BIKE',       'AVAILABLE', 100, TRUE, 'HUB-CENTRO'),
    ('EB-002', 'E_BIKE',       'AVAILABLE',  90, TRUE, 'HUB-CENTRO'),
    ('EB-003', 'E_BIKE',       'AVAILABLE',  75, TRUE, 'HUB-PRAIA'),
    ('EB-004', 'E_BIKE',       'AVAILABLE',  60, TRUE, 'HUB-PRAIA'),
    ('ES-001', 'E_SCOOTER',    'AVAILABLE', 100, TRUE, 'HUB-ESTACAO'),
    ('ES-002', 'E_SCOOTER',    'AVAILABLE',  85, TRUE, 'HUB-ESTACAO'),
    ('ES-003', 'E_SCOOTER',    'AVAILABLE',  40, TRUE, 'HUB-CENTRO'),
    ('CB-001', 'CARGO_BIKE',   'AVAILABLE', 100, TRUE, 'HUB-PORTO'),
    ('CB-002', 'CARGO_BIKE',   'AVAILABLE',  70, TRUE, 'HUB-PORTO'),
    ('AB-001', 'ADAPTED_BIKE', 'AVAILABLE',  95, TRUE, 'HUB-CENTRO');
