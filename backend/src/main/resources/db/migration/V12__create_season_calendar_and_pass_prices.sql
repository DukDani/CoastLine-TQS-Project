-- US2.1 (CL-41), BR8: every date belongs to exactly one season, and prices follow it. The calendar and the prices
-- are data the municipality configures (US4.1 adds the backoffice); these rows are a synthetic starting point.
-- V9 is left to CL-51 (maintenance tickets), which is open at the same time.

-- A date outside every period is LOW. Periods may overlap: an EVENT inside high season wins (see Season).
CREATE TABLE season_period (
    id        BIGSERIAL PRIMARY KEY,
    season    VARCHAR(8)  NOT NULL CHECK (season IN ('LOW', 'MID', 'HIGH', 'EVENT')),
    starts_on DATE        NOT NULL,
    ends_on   DATE        NOT NULL,
    name      VARCHAR(100) NOT NULL,
    CHECK (ends_on >= starts_on)
);
CREATE INDEX idx_season_period_dates ON season_period (starts_on, ends_on);

-- Product S4 scenario: high season 15 June to 15 September, plus the town festival weekend in August.
INSERT INTO season_period (season, starts_on, ends_on, name) VALUES
    ('MID',   '2026-04-01', '2026-06-14', 'Spring 2026'),
    ('HIGH',  '2026-06-15', '2026-09-15', 'Summer 2026'),
    ('EVENT', '2026-08-14', '2026-08-16', 'Town festival 2026'),
    ('MID',   '2026-09-16', '2026-10-31', 'Autumn 2026'),
    ('MID',   '2027-04-01', '2027-06-14', 'Spring 2027'),
    ('HIGH',  '2027-06-15', '2027-09-15', 'Summer 2027'),
    ('EVENT', '2027-08-13', '2027-08-15', 'Town festival 2027'),
    ('MID',   '2027-09-16', '2027-10-31', 'Autumn 2027');

-- Price of each product in each season, in euro cents. High season matches scenario S1: single trip 2.50, day pass 9.
CREATE TABLE pass_price (
    product     VARCHAR(16) NOT NULL CHECK (product IN ('SINGLE_TRIP', 'DAY', 'THREE_DAY', 'SEVEN_DAY')),
    season      VARCHAR(8)  NOT NULL CHECK (season IN ('LOW', 'MID', 'HIGH', 'EVENT')),
    price_cents INTEGER     NOT NULL CHECK (price_cents > 0),
    PRIMARY KEY (product, season)
);

INSERT INTO pass_price (product, season, price_cents) VALUES
    ('SINGLE_TRIP', 'LOW', 150), ('SINGLE_TRIP', 'MID', 200), ('SINGLE_TRIP', 'HIGH', 250), ('SINGLE_TRIP', 'EVENT', 300),
    ('DAY',         'LOW', 600), ('DAY',         'MID', 750), ('DAY',         'HIGH', 900), ('DAY',         'EVENT', 1100),
    ('THREE_DAY',   'LOW', 1500), ('THREE_DAY',  'MID', 1800), ('THREE_DAY',  'HIGH', 2200), ('THREE_DAY',  'EVENT', 2600),
    ('SEVEN_DAY',   'LOW', 2800), ('SEVEN_DAY',  'MID', 3400), ('SEVEN_DAY',  'HIGH', 4000), ('SEVEN_DAY',  'EVENT', 4800);
