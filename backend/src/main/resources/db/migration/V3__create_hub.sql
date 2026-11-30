CREATE TABLE hub (
    id        BIGSERIAL PRIMARY KEY,
    code      VARCHAR(32)      NOT NULL UNIQUE,
    name      VARCHAR(100)     NOT NULL,
    latitude  DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    capacity  INTEGER          NOT NULL CHECK (capacity > 0)
);

-- Synthetic seed data (fictional hubs). Codes match the hub_code of the vehicles seeded in V2.
INSERT INTO hub (code, name, latitude, longitude, capacity) VALUES
    ('HUB-CENTRO',  'Centro',  40.6405, -8.6538, 25),
    ('HUB-PRAIA',   'Praia',   40.6178, -8.7525, 30),
    ('HUB-ESTACAO', 'Estacao', 40.6443, -8.6411, 20),
    ('HUB-PORTO',   'Porto',   40.6596, -8.7240, 15);
