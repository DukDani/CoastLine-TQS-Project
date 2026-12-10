-- CL-21: representative, synthetic and fictional data for the deployed MVP.
--
-- Loaded only where Flyway's locations include classpath:db/seed (docker-compose.prod.yml), so tests and local
-- runs keep the small seed of the versioned migrations. As a repeatable migration it runs after every versioned
-- one, against the latest schema; it seeds once and then does nothing, even when this file changes.
--
-- What it adds, on top of the 4 hubs and 10 vehicles of V2/V3:
--   * 8 hubs (12 in all), two of them in the beach zone, and 190 vehicles (200 in all);
--   * 800 tourists and 7 staff accounts. None can log in: the password hash is not a BCrypt hash, so no
--     password matches it, and there is no credential in this file;
--   * from 1 April 2026 to yesterday, trips with the pass each one used, some booked first, and repairs with
--     their maintenance tickets, with more trips in high season and at the town festival than in low season;
--   * today, a few vehicles in use, reserved, in maintenance or retired, with their trip, booking or ticket;
--   * the status history of every seeded vehicle, which the KPIs (US8.1) are worked out from.
-- Times are local (Europe/Lisbon). random() is seeded, so the data is the same on every run of a given day.

DO $seed$
DECLARE
    first_day   CONSTANT date := DATE '2026-04-01';
    local_today CONSTANT date := (now() AT TIME ZONE 'Europe/Lisbon')::date;
    today_start CONSTANT timestamptz := local_today::timestamp AT TIME ZONE 'Europe/Lisbon';
    no_login    CONSTANT varchar := 'seeded-account-without-login';
BEGIN
    IF EXISTS (SELECT 1 FROM hub WHERE code = 'HUB-UNIVERSIDADE') THEN
        RAISE NOTICE 'CL-21 representative data is already there';
        RETURN;
    END IF;
    PERFORM setseed(0.21);

    -- Hubs. Capacities leave space at every hub, and the beach zone stays under its low-season cap of 30.
    INSERT INTO hub (code, name, latitude, longitude, capacity, zone_code) VALUES
        ('HUB-BARRA',         'Barra',        40.6431, -8.7458, 20, 'BEACH'),
        ('HUB-COSTA-NOVA',    'Costa Nova',   40.6121, -8.7516, 20, 'BEACH'),
        ('HUB-UNIVERSIDADE',  'Universidade', 40.6303, -8.6577, 40, NULL),
        ('HUB-FORUM',         'Forum',        40.6413, -8.6503, 30, NULL),
        ('HUB-GLORIA',        'Gloria',       40.6380, -8.6560, 20, NULL),
        ('HUB-ESGUEIRA',      'Esgueira',     40.6489, -8.6297, 25, NULL),
        ('HUB-SAO-BERNARDO',  'Sao Bernardo', 40.6243, -8.6386, 15, NULL),
        ('HUB-GAFANHA',       'Gafanha',      40.6283, -8.7181, 25, NULL)
    ON CONFLICT (code) DO NOTHING;

    -- Accounts. Tourists are adults; staff accounts have no birth date (V5).
    INSERT INTO app_user (email, password_hash, birth_date, role, created_at)
    SELECT format('seed.tourist.%s@example.test', lpad(n::text, 4, '0')), no_login,
           DATE '1955-01-01' + floor(random() * 18000)::int, 'TOURIST',
           (first_day - floor(random() * 60)::int)::timestamp AT TIME ZONE 'Europe/Lisbon'
    FROM generate_series(1, 800) AS n
    ON CONFLICT (email) DO NOTHING;

    INSERT INTO app_user (email, password_hash, birth_date, role, created_at)
    SELECT email, no_login, NULL, role, (first_day - 90)::timestamp AT TIME ZONE 'Europe/Lisbon'
    FROM (VALUES
        ('seed.operator.1@example.test',   'OPERATOR'),
        ('seed.operator.2@example.test',   'OPERATOR'),
        ('seed.technician.1@example.test', 'TECHNICIAN'),
        ('seed.technician.2@example.test', 'TECHNICIAN'),
        ('seed.technician.3@example.test', 'TECHNICIAN'),
        ('seed.technician.4@example.test', 'TECHNICIAN'),
        ('seed.manager@example.test',      'MUNICIPALITY_MANAGER')) AS staff (email, role)
    ON CONFLICT (email) DO NOTHING;

    -- Vehicles: how many at each hub, a type mix and what each one is doing today.
    CREATE TEMP TABLE seed_vehicle ON COMMIT DROP AS
    WITH allocation (hub_code, vehicles) AS (VALUES
            ('HUB-CENTRO', 14), ('HUB-PRAIA', 8), ('HUB-ESTACAO', 14), ('HUB-PORTO', 10),
            ('HUB-BARRA', 8), ('HUB-COSTA-NOVA', 8), ('HUB-UNIVERSIDADE', 34), ('HUB-FORUM', 26),
            ('HUB-GLORIA', 16), ('HUB-ESGUEIRA', 19), ('HUB-SAO-BERNARDO', 12), ('HUB-GAFANHA', 21)),
        numbered AS (
            SELECT a.hub_code, row_number() OVER (ORDER BY a.hub_code, s.n)::int AS idx
            FROM allocation a CROSS JOIN LATERAL generate_series(1, a.vehicles) AS s (n)),
        typed AS (
            SELECT idx, hub_code,
                   CASE WHEN (idx * 37) % 100 < 45 THEN 'E_BIKE'
                        WHEN (idx * 37) % 100 < 80 THEN 'E_SCOOTER'
                        WHEN (idx * 37) % 100 < 92 THEN 'CARGO_BIKE'
                        ELSE 'ADAPTED_BIKE' END AS type
            FROM numbered)
    SELECT t.idx, t.hub_code, t.type,
           CASE t.type WHEN 'E_BIKE' THEN 'EB' WHEN 'E_SCOOTER' THEN 'ES' WHEN 'CARGO_BIKE' THEN 'CB' ELSE 'AB' END
               || '-' || (100 + row_number() OVER (PARTITION BY t.type ORDER BY t.idx)) AS code,
           CASE WHEN t.idx % 47 = 0 THEN 'RETIRED'
                WHEN t.idx % 24 = 5 THEN 'IN_USE'
                WHEN t.idx % 24 = 11 THEN 'RESERVED'
                WHEN t.idx % 24 = 17 THEN 'MAINTENANCE'
                ELSE 'AVAILABLE' END AS status
    FROM typed t;

    -- A code registered by hand on the deployed app is left alone, with no seeded history.
    DELETE FROM seed_vehicle sv WHERE EXISTS (SELECT 1 FROM vehicle v WHERE v.code = sv.code);

    INSERT INTO vehicle (code, type, status, battery_level, locked, hub_code, latitude, longitude)
    SELECT sv.code, sv.type, sv.status,
           CASE WHEN sv.status = 'MAINTENANCE' THEN 5 + floor(random() * 40)::int
                ELSE 30 + floor(random() * 71)::int END,
           sv.status <> 'IN_USE', sv.hub_code, h.latitude, h.longitude
    FROM seed_vehicle sv JOIN hub h ON h.code = sv.hub_code;

    -- Every day from the first one to yesterday, with its season (BR8: a day no period covers is low season).
    CREATE TEMP TABLE seed_day ON COMMIT DROP AS
    SELECT d::date AS day, (d::date - first_day) AS day_no,
           coalesce((SELECT sp.season FROM season_period sp WHERE d::date BETWEEN sp.starts_on AND sp.ends_on
                     LIMIT 1), 'LOW') AS season,
           -- BR14's SLA season is fixed (15 June to 15 September), not the calendar
           to_char(d, 'MM-DD') BETWEEN '06-15' AND '09-15' AS sla_high
    FROM generate_series(first_day::timestamp, (local_today - 1)::timestamp, interval '1 day') AS d;

    -- Per vehicle and day: a repair (about one in 45 days) or up to four trips, one per three-hour slot.
    -- A vehicle in maintenance today has been idle for three days, so its open ticket can be overdue.
    CREATE TEMP TABLE seed_vehicle_day ON COMMIT DROP AS
    SELECT sv.idx, sv.code, d.day, d.day_no, d.season, d.sla_high, random() < 1.0 / 45 AS repair
    FROM seed_vehicle sv CROSS JOIN seed_day d
    WHERE NOT (sv.status = 'MAINTENANCE' AND d.day >= local_today - 3);

    -- Slots start at 08:00, 11:00, 14:00 and 17:00 plus up to 20 min and last at most 140 min, so a vehicle's
    -- trips never overlap. A tourist rides at most once a day: (idx * 4 + slot) differs for every trip of a day.
    CREATE TEMP TABLE seed_trip ON COMMIT DROP AS
    WITH slot AS (
        SELECT vd.*, s.slot, random() AS draw
        FROM seed_vehicle_day vd CROSS JOIN generate_series(0, 3) AS s (slot)
        WHERE NOT vd.repair),
    chosen AS (
        SELECT *,
               (vd.day + make_interval(hours => 8 + 3 * vd.slot, mins => floor(random() * 20)::int))
                   AT TIME ZONE 'Europe/Lisbon' AS started_at,
               CASE WHEN random() < 0.03 THEN 121 + floor(random() * 19)::int  -- overtime (BR5)
                    ELSE 6 + floor(random() * 70)::int END AS minutes
        FROM slot vd
        WHERE vd.draw < CASE vd.season WHEN 'LOW' THEN 0.07 WHEN 'MID' THEN 0.15
                                       WHEN 'HIGH' THEN 0.33 ELSE 0.55 END)
    SELECT c.code AS vehicle_code,
           format('seed.tourist.%s@example.test', lpad((((c.idx * 4 + c.slot + c.day_no * 7) % 800) + 1)::text, 4, '0'))
               AS user_email,
           c.started_at,
           c.started_at + make_interval(mins => c.minutes) AS ended_at,
           c.season,
           CASE WHEN random() < 0.15 THEN c.started_at - make_interval(mins => 1 + floor(random() * 19)::int) END
               AS booked_at,
           CASE WHEN random() < 0.50 THEN 'SINGLE_TRIP' WHEN random() < 0.70 THEN 'DAY'
                WHEN random() < 0.65 THEN 'THREE_DAY' ELSE 'SEVEN_DAY' END AS product
    FROM chosen c;

    -- Today: one trip in progress per vehicle in use, by a tourist who has not ridden today.
    INSERT INTO seed_trip (vehicle_code, user_email, started_at, ended_at, season, booked_at, product)
    SELECT sv.code,
           format('seed.tourist.%s@example.test', lpad((((sv.idx * 4) % 800) + 1)::text, 4, '0')),
           today_start + (now() - today_start) * (0.5 + random() / 2), NULL,
           coalesce((SELECT sp.season FROM season_period sp WHERE local_today BETWEEN sp.starts_on AND sp.ends_on
                     LIMIT 1), 'LOW'),
           NULL, 'DAY'
    FROM seed_vehicle sv WHERE sv.status = 'IN_USE';

    -- The pass each trip used (US2.1), bought before it at that season's price and first unlocked by it (BR6).
    WITH new_pass AS (
        INSERT INTO pass (user_email, product, season, price_cents, payment_reference, purchased_at, started_at,
                          valid_until)
        SELECT t.user_email, t.product, t.season, pp.price_cents, 'seed-' || md5(t.user_email || t.started_at),
               coalesce(t.booked_at, t.started_at) - make_interval(mins => 5 + floor(random() * 100)::int),
               t.started_at,
               CASE t.product WHEN 'SINGLE_TRIP' THEN NULL
                   ELSE ((t.started_at AT TIME ZONE 'Europe/Lisbon')::date
                         + CASE t.product WHEN 'DAY' THEN 0 WHEN 'THREE_DAY' THEN 2 ELSE 6 END
                         + time '23:59:59') AT TIME ZONE 'Europe/Lisbon' END
        FROM seed_trip t JOIN pass_price pp ON pp.product = t.product AND pp.season = t.season
        RETURNING id, user_email, started_at)
    INSERT INTO trip (vehicle_code, user_email, started_at, ended_at, pass_id)
    SELECT t.vehicle_code, t.user_email, t.started_at, t.ended_at, p.id
    FROM seed_trip t JOIN new_pass p ON p.user_email = t.user_email AND p.started_at = t.started_at;

    -- Bookings unlocked by their trip (US3.2), and today's bookings that still hold a vehicle.
    INSERT INTO booking (vehicle_code, user_email, starts_at, ends_at, status, created_at)
    SELECT vehicle_code, user_email, started_at, started_at + interval '1 hour', 'UNLOCKED', booked_at
    FROM seed_trip WHERE booked_at IS NOT NULL;

    CREATE TEMP TABLE seed_booking ON COMMIT DROP AS
    SELECT sv.code AS vehicle_code,
           format('seed.tourist.%s@example.test', lpad((((sv.idx * 4 + 1) % 800) + 1)::text, 4, '0')) AS user_email,
           today_start + (now() - today_start) * random() AS created_at,
           date_trunc('hour', now()) + make_interval(hours => 2 + floor(random() * 30)::int) AS starts_at
    FROM seed_vehicle sv WHERE sv.status = 'RESERVED';

    INSERT INTO booking (vehicle_code, user_email, starts_at, ends_at, status, created_at)
    SELECT vehicle_code, user_email, starts_at, starts_at + interval '2 hours', 'BOOKED', created_at
    FROM seed_booking;

    -- Repairs: closed tickets on the repair days (BR14: 4 h SLA in high season, 24 h otherwise), and an open one
    -- for each vehicle in maintenance today.
    CREATE TEMP TABLE seed_ticket ON COMMIT DROP AS
    SELECT vd.code AS vehicle_code, vd.sla_high, opened.at AS opened_at,
           opened.at + make_interval(mins => CASE WHEN vd.sla_high THEN 60 + floor(random() * 216)::int
                                                  ELSE 120 + floor(random() * 720)::int END) AS closed_at
    FROM seed_vehicle_day vd
    CROSS JOIN LATERAL (SELECT (vd.day + make_interval(hours => 7, mins => floor(random() * 180)::int))
                                   AT TIME ZONE 'Europe/Lisbon' AS at) AS opened
    WHERE vd.repair
    UNION ALL
    SELECT o.code, to_char(o.at AT TIME ZONE 'Europe/Lisbon', 'MM-DD') BETWEEN '06-15' AND '09-15', o.at, NULL
    FROM (SELECT code, now() - make_interval(mins => 30 + floor(random() * 2400)::int) AS at
          FROM seed_vehicle WHERE status = 'MAINTENANCE') AS o;

    INSERT INTO maintenance_ticket (vehicle_code, description, opened_by, technician_email, sla_season, sla_hours,
                                    opened_at, deadline_at, status, closed_at, sla_breached)
    SELECT t.vehicle_code,
           (ARRAY['Brakes feel soft', 'Flat rear tyre', 'Battery does not charge', 'Chain slips under load',
                  'Display stays off', 'Lock does not close', 'Bell missing'])[1 + floor(random() * 7)::int],
           CASE WHEN random() < 0.5 THEN 'seed.operator.1@example.test' ELSE 'seed.operator.2@example.test' END,
           format('seed.technician.%s@example.test', 1 + floor(random() * 4)::int),
           CASE WHEN t.sla_high THEN 'HIGH' ELSE 'OTHER' END,
           CASE WHEN t.sla_high THEN 4 ELSE 24 END,
           t.opened_at,
           t.opened_at + make_interval(hours => CASE WHEN t.sla_high THEN 4 ELSE 24 END),
           CASE WHEN t.closed_at IS NULL THEN 'OPEN' ELSE 'CLOSED' END,
           t.closed_at,
           t.closed_at IS NOT NULL
               AND t.closed_at > t.opened_at + make_interval(hours => CASE WHEN t.sla_high THEN 4 ELSE 24 END)
    FROM seed_ticket t;

    -- Status history (BR13, US8.1): a snapshot on the first day, then every change the rows above imply.
    INSERT INTO vehicle_status_history (vehicle_code, from_status, to_status, event_kind, changed_at)
    SELECT code, NULL, 'AVAILABLE', 'SNAPSHOT', first_day::timestamp AT TIME ZONE 'Europe/Lisbon'
    FROM seed_vehicle
    UNION ALL
    SELECT vehicle_code, 'AVAILABLE', 'RESERVED', 'TRANSITION', booked_at FROM seed_trip WHERE booked_at IS NOT NULL
    UNION ALL
    SELECT vehicle_code, CASE WHEN booked_at IS NULL THEN 'AVAILABLE' ELSE 'RESERVED' END, 'IN_USE', 'TRANSITION',
           started_at
    FROM seed_trip
    UNION ALL
    SELECT vehicle_code, 'IN_USE', 'AVAILABLE', 'TRANSITION', ended_at FROM seed_trip WHERE ended_at IS NOT NULL
    UNION ALL
    SELECT vehicle_code, 'AVAILABLE', 'MAINTENANCE', 'TRANSITION', opened_at FROM seed_ticket
    UNION ALL
    SELECT vehicle_code, 'MAINTENANCE', 'AVAILABLE', 'TRANSITION', closed_at FROM seed_ticket
    WHERE closed_at IS NOT NULL
    UNION ALL
    SELECT vehicle_code, 'AVAILABLE', 'RESERVED', 'TRANSITION', created_at FROM seed_booking
    UNION ALL
    SELECT code, 'AVAILABLE', 'RETIRED', 'TRANSITION', today_start + (now() - today_start) * random()
    FROM seed_vehicle WHERE status = 'RETIRED';
END
$seed$;
