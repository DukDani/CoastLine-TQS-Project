import http from 'k6/http'
import exec from 'k6/execution'
import { check } from 'k6'
import { Rate } from 'k6/metrics'

/**
 * T10 (CL-24): stress and soak tests of the booking flow (search the available vehicles, then book one), beyond the
 * SLO run in slo.js. K6_PROFILE picks the test:
 *
 * - stress: the rate of booking flows climbs in steps from 5/s to K6_STRESS_PEAK/s (default 200), far past the SLO
 *   load (50 tourists booking once), and stays there for a minute. It shows where latency starts to grow; the pass criterion is that the
 *   API keeps answering correctly (no 5xx, every booking created), not that it stays under the SLO latency.
 * - soak: a steady 5 booking flows/s for K6_SOAK_MINUTES (default 10). The booking p95 must stay under the SLO
 *   limit in the first and in the last part of the run, so a slow leak (connections, memory) shows as a fail.
 *
 * Every flow books its own vehicle and hour, so a refused booking can only come from the load, never from a clash.
 */

const BASE_URL = (__ENV.K6_BASE_URL || '').replace(/\/$/, '')
const ADMIN_EMAIL = __ENV.K6_ADMIN_EMAIL || ''
const ADMIN_PASSWORD = __ENV.K6_ADMIN_PASSWORD || ''
const LOAD_EMAIL_PREFIX = __ENV.K6_LOAD_EMAIL_PREFIX || ''
const LOAD_PASSWORD = __ENV.K6_LOAD_PASSWORD || ''
const PROFILE = __ENV.K6_PROFILE || 'stress'
// tokens last an hour (coastline.security.token-validity), so a soak run must end before they expire
const SOAK_MINUTES = Math.min(Number(__ENV.K6_SOAK_MINUTES || 10), 50)
// the stress peak in booking flows per second; the steps before it are a quarter and a half of it
const STRESS_PEAK = Number(__ENV.K6_STRESS_PEAK || 200)
const RUN_ID = (__ENV.K6_RUN_ID || Date.now().toString(36)).slice(-6).toUpperCase()

const TOURISTS = 20
const VEHICLES = 40
const HUB_CODES = ['HUB-CENTRO', 'HUB-PRAIA', 'HUB-ESTACAO', 'HUB-PORTO']
const BOOKING_P95_LIMIT_MS = 500
const STRESS_P95_WARNING_MS = 2000
// a soak run is "late" from this share of its duration on; its latency is compared with the early part
const LATE_FROM = 0.8

const booking5xxRate = new Rate('booking_5xx_rate')
const bookingCreatedRate = new Rate('booking_created_rate')

const profiles = {
  stress: {
    scenarios: {
      stress: {
        executor: 'ramping-arrival-rate',
        exec: 'bookingFlow',
        startRate: 5,
        timeUnit: '1s',
        // starting VUs during the run is slow and drops iterations, so most are started before it
        preAllocatedVUs: 250,
        maxVUs: 500,
        stages: [
          { duration: '30s', target: 5 },
          { duration: '1m', target: STRESS_PEAK / 4 },
          { duration: '1m', target: STRESS_PEAK / 2 },
          { duration: '1m', target: STRESS_PEAK },
          { duration: '1m', target: STRESS_PEAK },
          { duration: '30s', target: 0 },
        ],
      },
    },
    thresholds: {
      booking_5xx_rate: ['rate<0.01'],
      booking_created_rate: ['rate>0.99'],
      // only a warning line: past the SLO load the latency may grow, but it must not run away
      'http_req_duration{endpoint:booking}': [`p(95)<${STRESS_P95_WARNING_MS}`],
      dropped_iterations: ['count<1'],
      // never fail: they make k6 report these sub-metrics in the summary
      'http_req_duration{endpoint:vehicle-search}': ['max>=0'],
      'http_req_duration{endpoint:booking,phase:quarter}': ['max>=0'],
      'http_req_duration{endpoint:booking,phase:half}': ['max>=0'],
      'http_req_duration{endpoint:booking,phase:peak}': ['max>=0'],
    },
  },
  soak: {
    scenarios: {
      soak: {
        executor: 'constant-arrival-rate',
        exec: 'bookingFlow',
        rate: 5,
        timeUnit: '1s',
        duration: `${SOAK_MINUTES}m`,
        preAllocatedVUs: 20,
        maxVUs: 100,
      },
    },
    thresholds: {
      booking_5xx_rate: ['rate<0.01'],
      booking_created_rate: ['rate>0.99'],
      'http_req_duration{endpoint:booking}': ['max>=0'],
      'http_req_duration{endpoint:booking,phase:early}': [`p(95)<${BOOKING_P95_LIMIT_MS}`],
      'http_req_duration{endpoint:booking,phase:late}': [`p(95)<${BOOKING_P95_LIMIT_MS}`],
      dropped_iterations: ['count<1'],
      // never fails: makes k6 report these sub-metrics in the summary
      'http_req_duration{endpoint:vehicle-search}': ['max>=0'],
    },
  },
}

if (!profiles[PROFILE]) {
  throw new Error(`K6_PROFILE must be stress or soak, not ${PROFILE}`)
}

export const options = { ...profiles[PROFILE], summaryTrendStats: ['avg', 'p(95)', 'p(99)', 'max'] }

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

export function setup() {
  if (!BASE_URL || !ADMIN_EMAIL || !ADMIN_PASSWORD || !LOAD_EMAIL_PREFIX || !LOAD_PASSWORD) {
    throw new Error('Set K6_BASE_URL, K6_ADMIN_* and K6_LOAD_* before running the stress or soak test')
  }
  const adminHeaders = {
    Authorization: `Bearer ${login(ADMIN_EMAIL, ADMIN_PASSWORD, 'test admin')}`,
    'Content-Type': 'application/json',
  }

  const tokens = []
  for (let index = 0; index < TOURISTS; index += 1) {
    const email = `${LOAD_EMAIL_PREFIX}${RUN_ID.toLowerCase()}-${String(index + 1).padStart(2, '0')}@example.test`
    const signup = http.post(
      `${BASE_URL}/api/auth/signup`,
      JSON.stringify({ email, password: LOAD_PASSWORD, birthDate: '1990-01-01' }),
      { headers: { 'Content-Type': 'application/json' }, tags: { name: 'POST /api/auth/signup (fixture)' } },
    )
    if (signup.status !== 201) {
      throw new Error(`Tourist fixture ${index + 1} signup failed with HTTP ${signup.status}`)
    }
    tokens.push(login(email, LOAD_PASSWORD, `tourist ${index + 1}`))
  }

  const vehicleCodes = []
  for (let index = 0; index < VEHICLES; index += 1) {
    const code = `CL24-${RUN_ID}-${String(index + 1).padStart(2, '0')}`
    const vehicle = http.post(
      `${BASE_URL}/api/vehicles`,
      JSON.stringify({ code, type: 'E_BIKE', hubCode: HUB_CODES[index % HUB_CODES.length] }),
      { headers: adminHeaders, tags: { name: 'POST /api/vehicles (fixture)' } },
    )
    if (vehicle.status !== 201) {
      throw new Error(`Vehicle fixture ${code} registration failed with HTTP ${vehicle.status}`)
    }
    vehicleCodes.push(code)
  }

  // bookings start tomorrow at 00:00 UTC, one hour per slot, so each (vehicle, slot) pair is booked once
  const firstSlot = new Date()
  firstSlot.setUTCHours(24, 0, 0, 0)
  return { tokens, vehicleCodes, firstSlotMs: firstSlot.getTime(), startedAtMs: Date.now() }
}

/** The part of the run a request falls in, to compare latency between parts: the steps of the stress ramp, or the
 * early and late part of a soak run. */
function phaseAt(elapsedMs) {
  if (PROFILE === 'soak') {
    return elapsedMs >= SOAK_MINUTES * 60 * 1000 * LATE_FROM ? 'late' : 'early'
  }
  if (elapsedMs < 30_000) return 'warm-up'
  if (elapsedMs < 90_000) return 'quarter'
  if (elapsedMs < 150_000) return 'half'
  return 'peak'
}

export function bookingFlow(data) {
  const iteration = exec.scenario.iterationInTest
  const vehicleCode = data.vehicleCodes[iteration % VEHICLES]
  const startsAt = new Date(data.firstSlotMs + Math.floor(iteration / VEHICLES) * 60 * 60 * 1000)
  const endsAt = new Date(startsAt.getTime() + 60 * 60 * 1000)
  const phase = phaseAt(Date.now() - data.startedAtMs)

  const search = http.get(`${BASE_URL}/api/vehicles/available`, {
    tags: { name: 'GET /api/vehicles/available', endpoint: 'vehicle-search', phase },
  })
  check(search, { 'vehicle search succeeds': (response) => response.status === 200 })

  const booking = http.post(
    `${BASE_URL}/api/bookings`,
    JSON.stringify({ vehicleCode, startsAt: startsAt.toISOString(), endsAt: endsAt.toISOString() }),
    {
      headers: { Authorization: `Bearer ${data.tokens[iteration % TOURISTS]}`, 'Content-Type': 'application/json' },
      tags: { name: 'POST /api/bookings', endpoint: 'booking', phase },
    },
  )
  booking5xxRate.add(booking.status >= 500)
  bookingCreatedRate.add(booking.status === 201)
  if (booking.status !== 201) {
    console.error(`booking ${vehicleCode} at ${startsAt.toISOString()} returned HTTP ${booking.status}`)
  }
  check(booking, { 'booking is created': (response) => response.status === 201 })
}

function line(data, label, metricName) {
  const metric = data.metrics[metricName]
  if (!metric) return `  ${label}: no data`
  const v = metric.values
  return `  ${label}: p95 ${v['p(95)'].toFixed(1)} ms, p99 ${v['p(99)'].toFixed(1)} ms, max ${v.max.toFixed(1)} ms`
}

export function handleSummary(data) {
  const failed = Object.entries(data.metrics)
    .filter(([, metric]) => metric.thresholds && Object.values(metric.thresholds).some((t) => !t.ok))
    .map(([name]) => name)
  const value = (name, key) => (data.metrics[name] ? data.metrics[name].values[key] : 0)
  const report = [
    '',
    `${PROFILE} run finished in ${(data.state.testRunDurationMs / 1000).toFixed(1)} s`,
    `  booking flows: ${value('iterations', 'count')} (${value('iterations', 'rate').toFixed(1)}/s), `
      + `dropped ${value('dropped_iterations', 'count')}, peak VUs ${value('vus_max', 'max')}`,
    `  bookings created: ${(value('booking_created_rate', 'rate') * 100).toFixed(2)}%, `
      + `5xx: ${(value('booking_5xx_rate', 'rate') * 100).toFixed(2)}%`,
    line(data, 'booking', 'http_req_duration{endpoint:booking}'),
    line(data, 'vehicle search', 'http_req_duration{endpoint:vehicle-search}'),
    ...(PROFILE === 'soak' ? [line(data, 'booking, early part', 'http_req_duration{endpoint:booking,phase:early}'),
      line(data, 'booking, last 20%', 'http_req_duration{endpoint:booking,phase:late}')] : [
      line(data, `booking, ramp to ${STRESS_PEAK / 4}/s`, 'http_req_duration{endpoint:booking,phase:quarter}'),
      line(data, `booking, ramp to ${STRESS_PEAK / 2}/s`, 'http_req_duration{endpoint:booking,phase:half}'),
      line(data, `booking, ramp to and hold ${STRESS_PEAK}/s`, 'http_req_duration{endpoint:booking,phase:peak}')]),
    failed.length ? `  thresholds FAILED: ${failed.join(', ')}` : '  all thresholds passed',
    '',
  ].join('\n')
  const metrics = Object.fromEntries(Object.entries(data.metrics).map(([name, metric]) => [name, {
    type: metric.type,
    values: metric.values,
    thresholds: metric.thresholds,
  }]))
  return {
    stdout: report,
    [`artifacts/k6-${PROFILE}-summary.json`]: JSON.stringify(
      { profile: PROFILE, runDurationMs: data.state.testRunDurationMs, metrics }, null, 2),
  }
}
