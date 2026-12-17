import http from 'k6/http'
import exec from 'k6/execution'
import { check, sleep } from 'k6'
import { Rate, Trend } from 'k6/metrics'

const BASE_URL = (__ENV.K6_BASE_URL || '').replace(/\/$/, '')
const ADMIN_EMAIL = __ENV.K6_ADMIN_EMAIL || ''
const ADMIN_PASSWORD = __ENV.K6_ADMIN_PASSWORD || ''
const LOAD_EMAIL_PREFIX = __ENV.K6_LOAD_EMAIL_PREFIX || ''
const LOAD_PASSWORD = __ENV.K6_LOAD_PASSWORD || ''
const USERS = 50
const OBSERVATION_SECONDS = 35
const BOOKING_P95_LIMIT_MS = 500
const BOOKING_5XX_LIMIT = 0.01
const TELEMETRY_P95_LIMIT_SECONDS = 5
const MIN_TELEMETRY_READINGS_PER_SECOND = 9.5
const HUB_CODES = ['HUB-CENTRO', 'HUB-PRAIA', 'HUB-ESTACAO', 'HUB-PORTO']

const booking5xxRate = new Rate('booking_5xx_rate')
const bookingFlowSuccessRate = new Rate('booking_flow_success_rate')
const telemetryLagP95 = new Trend('telemetry_lag_p95_seconds', true)
const telemetryReadingsPerSecond = new Trend('telemetry_readings_per_second', true)
const telemetryRateGuard = new Rate('telemetry_rate_guard')
const VEHICLE_PREFIX = __ENV.K6_VEHICLE_PREFIX || 'CL22NEXT-'

export const options = {
  scenarios: {
    booking_load: {
      executor: 'per-vu-iterations',
      exec: 'bookingLoad',
      vus: USERS,
      iterations: 1,
      maxDuration: '2m',
      gracefulStop: '10s',
    },
  },
  thresholds: {
    'http_req_duration{endpoint:booking}': [`p(95)<${BOOKING_P95_LIMIT_MS}`],
    booking_5xx_rate: [`rate<${BOOKING_5XX_LIMIT}`],
    booking_flow_success_rate: ['rate>0.99'],
    telemetry_lag_p95_seconds: [`p(95)<${TELEMETRY_P95_LIMIT_SECONDS}`],
    telemetry_readings_per_second: [`min>=${MIN_TELEMETRY_READINGS_PER_SECOND}`],
    telemetry_rate_guard: ['rate>0.99'],
  },
}

function login(email, password, label) {
  const response = http.post(
    `${BASE_URL}/api/auth/login`,
    JSON.stringify({ email, password }),
    { headers: { 'Content-Type': 'application/json' }, tags: { name: `POST /api/auth/login (${label})` } },
  )
  if (response.status !== 200 || !response.json('accessToken')) {
    throw new Error(`${label} login failed with HTTP ${response.status}`)
  }
  return response.json('accessToken')
}

function metrics(token) {
  const day = new Date().toISOString().slice(0, 10)
  const response = http.get(
    `${BASE_URL}/api/kpis?from=${day}&to=${day}&season=CUSTOM`,
    { headers: { Authorization: `Bearer ${token}` }, tags: { name: 'GET /api/kpis (SLO telemetry sample)' } },
  )
  if (response.status !== 200) {
    throw new Error(`Reading SLO metrics failed with HTTP ${response.status}; check metrics account access`)
  }
  return response.json('technicalMetrics')
}

function nextHighSeasonStart() {
  const now = new Date()
  let year = now.getUTCFullYear()
  let start = new Date(Date.UTC(year, 6, 1, 12, 0, 0))
  if (start.getTime() <= now.getTime()) {
    year += 1
    start = new Date(Date.UTC(year, 6, 1, 12, 0, 0))
  }
  return start
}

export function setup() {
  if (!BASE_URL || !ADMIN_EMAIL || !ADMIN_PASSWORD || !LOAD_EMAIL_PREFIX || !LOAD_PASSWORD) {
    throw new Error('Set K6_BASE_URL, K6_ADMIN_* and K6_LOAD_* before running the SLO test')
  }

  const adminToken = login(ADMIN_EMAIL, ADMIN_PASSWORD, 'test admin')
  const adminHeaders = {
    Authorization: `Bearer ${adminToken}`,
    'Content-Type': 'application/json',
  }
  const loadTokens = []

  for (let index = 0; index < USERS; index += 1) {
    const email = `${LOAD_EMAIL_PREFIX}${String(index + 1).padStart(3, '0')}@example.test`
    const signupResponse = http.post(
      `${BASE_URL}/api/auth/signup`,
      JSON.stringify({ email, password: LOAD_PASSWORD, birthDate: '1990-01-01' }),
      { headers: { 'Content-Type': 'application/json' }, tags: { name: 'POST /api/auth/signup (load fixture)' } },
    )
    if (signupResponse.status !== 201) {
      throw new Error(`Tourist fixture ${index + 1} signup failed with HTTP ${signupResponse.status}`)
    }
    loadTokens.push(login(email, LOAD_PASSWORD, `tourist ${index + 1}`))
  }

  for (let index = 0; index < USERS; index += 1) {
    const code = `${VEHICLE_PREFIX}${String(index + 1).padStart(3, '0')}`
    const vehicleResponse = http.post(
      `${BASE_URL}/api/vehicles`,
      JSON.stringify({ code, type: 'E_BIKE', hubCode: HUB_CODES[index % HUB_CODES.length] }),
      { headers: adminHeaders, tags: { name: 'POST /api/vehicles (load fixture)' } },
    )
    if (vehicleResponse.status !== 201) {
      throw new Error(`Vehicle fixture ${code} registration failed with HTTP ${vehicleResponse.status}`)
    }
  }

  const availableResponse = http.get(`${BASE_URL}/api/vehicles/available`, {
    tags: { name: 'GET /api/vehicles/available (SLO preflight)' },
  })
  if (availableResponse.status !== 200) {
    throw new Error(`Available-vehicle search failed with HTTP ${availableResponse.status}`)
  }
  const available = availableResponse.json()
  const loadVehicles = Array.isArray(available)
    ? available.filter((vehicle) => vehicle.code.startsWith(VEHICLE_PREFIX))
    : []
  if (loadVehicles.length < USERS) {
    throw new Error(`SLO run requires at least ${USERS} available ${VEHICLE_PREFIX} vehicles; found ${loadVehicles.length}`)
  }

  return {
    loadTokens,
    metricsToken: adminToken,
    vehicleCodes: loadVehicles.slice(0, USERS).map((vehicle) => vehicle.code),
    initialTelemetryCount: metrics(adminToken).telemetrySampleCount,
  }
}

export function bookingLoad(data) {
  const index = exec.scenario.iterationInTest
  const vehicleCode = data.vehicleCodes[index]
  const headers = { Authorization: `Bearer ${data.loadTokens[index]}` }
  const search = http.get(`${BASE_URL}/api/vehicles/available`, {
    tags: { name: 'GET /api/vehicles/available', endpoint: 'vehicle-search' },
  })
  const candidates = search.status === 200 ? search.json() : []
  const selectedVehicleIsAvailable = Array.isArray(candidates)
    && candidates.some((vehicle) => vehicle.code === vehicleCode)
  check(search, {
    'vehicle search succeeds': (response) => response.status === 200,
    'assigned vehicle is still available': () => selectedVehicleIsAvailable,
  })

  if (!selectedVehicleIsAvailable) {
    console.error(`VU ${__VU}: assigned test vehicle ${vehicleCode} is no longer available during the search`)
    bookingFlowSuccessRate.add(false)
    return
  }

  const startsAt = nextHighSeasonStart()
  const endsAt = new Date(startsAt.getTime() + 60 * 60 * 1000)
  const response = http.post(
    `${BASE_URL}/api/bookings`,
    JSON.stringify({ vehicleCode, startsAt: startsAt.toISOString(), endsAt: endsAt.toISOString() }),
    { headers: { ...headers, 'Content-Type': 'application/json' }, tags: { endpoint: 'booking' } },
  )
  booking5xxRate.add(response.status >= 500)
  bookingFlowSuccessRate.add(response.status === 201)
  if (response.status !== 201) {
    console.error(`VU ${__VU}: booking returned HTTP ${response.status}: ${response.body.slice(0, 240)}`)
  }
  check(response, {
    'booking is created': (result) => result.status === 201,
  })

  if (index === 0) {
    telemetrySlo(data)
  }
}

export function telemetrySlo(data) {
  const startedAt = Date.now()
  sleep(OBSERVATION_SECONDS)
  const current = metrics(data.metricsToken)
  const elapsedSeconds = (Date.now() - startedAt) / 1000
  const readingsPerSecond = (current.telemetrySampleCount - data.initialTelemetryCount) / elapsedSeconds
  const lag = current.telemetryLagP95Seconds == null ? 999 : current.telemetryLagP95Seconds

  telemetryLagP95.add(lag)
  telemetryReadingsPerSecond.add(readingsPerSecond)
  telemetryRateGuard.add(readingsPerSecond >= MIN_TELEMETRY_READINGS_PER_SECOND)
  check(current, {
    'telemetry lag p95 is under five seconds': (result) => result.telemetryLagP95Seconds != null
      && result.telemetryLagP95Seconds < TELEMETRY_P95_LIMIT_SECONDS,
    'simulator provides about ten readings per second': () => readingsPerSecond >= MIN_TELEMETRY_READINGS_PER_SECOND,
  })
}

export function handleSummary(data) {
  const metrics = Object.fromEntries(Object.entries(data.metrics).map(([name, metric]) => [name, {
    type: metric.type,
    values: metric.values,
    thresholds: metric.thresholds,
  }]))
  const summary = {
    runDurationMs: data.state.testRunDurationMs,
    metrics,
  }
  return {
    'artifacts/k6-slo-summary.json': JSON.stringify(summary, null, 2),
  }
}
