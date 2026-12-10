# CL-24 k6 stress and soak runs (T10) — 2026-12-10

**Result: the soak test and the stress test at the default peak (200/s) passed every threshold. Pushed to
1000/s, the stack reached its limit near 500 booking flows/s: latency grew and k6 dropped iterations, but no
request failed and every booking was created.**

These were isolated local Docker runs of `tests/k6/stress.js` against a disposable backend, PostgreSQL, RabbitMQ
and simulator stack (`docker compose up backend simulator`, simulator at 10 readings/s), on one Windows laptop
that also ran k6. A shared machine means the limit found is the limit of the whole setup, not of the backend
alone. The Performance workflow's `stress` and `soak` choices run the same script on a GitHub runner.

A booking flow is a search of the available vehicles followed by one booking. For comparison, the SLO run
(CL-22) is 50 flows in total.

## Stress

| Peak (`K6_STRESS_PEAK`) | Flows (average rate) | Booking p95 by step: ramp to ¼ / ½ / peak and hold | Booking p99, max | Created, 5xx | Dropped | Thresholds |
|---|---:|---|---|---|---:|---|
| 200/s (default) | 30,299 (100/s) | 5.9 / 5.3 / 5.4 ms | 6.9 ms, 249 ms | 100%, 0% | 0 | Pass |
| 400/s | 60,299 (199/s) | 5.4 / 6.2 / 5.8 ms | 8.7 ms, 264 ms | 100%, 0% | 0 | Pass |
| 1000/s (exploratory) | 144,025 (476/s) | 5.6 / 5.5 / 53.1 ms | 913 ms, 2.5 s (peak step) | 100%, 0% | 6,274 | Fail: `dropped_iterations` |

- Up to 500 flows/s, booking latency stays flat at about 5–6 ms p95.
- Between 500 and 1000 flows/s the setup saturates: all 500 virtual users were busy, the achieved rate stayed
  near 476/s, the peak step's p99 rose to 913 ms and k6 could not start 6,274 flows on time.
- Even then the API degraded gracefully: no HTTP 5xx, no refused booking, booking p95 53 ms (under the SLO's
  500 ms).
- An earlier 200/s run with 50 pre-started virtual users dropped 53 flows because k6 was starting users during
  the run; the script now starts 250 before it.

## Soak

| Duration, rate | Flows | Booking p95, p99: first 80% | Booking p95, p99: last 20% | Created, 5xx | Dropped | Thresholds |
|---|---:|---|---|---|---:|---|
| 10 min, 5/s | 3,001 | 6.4 ms, 10.5 ms | 7.1 ms, 14.3 ms | 100%, 0% | 0 | Pass |

The latency at the end of the run is close to the start, both far under 500 ms. Backend memory was 740 MiB after
the soak, the same as before it (740 MiB after the stress runs), so the run shows no leak over 10 minutes. A
longer soak (up to 50 minutes) can be dispatched from the workflow.

The runs used synthetic accounts (`@example.test`) and vehicles in the temporary database, and throwaway
credentials. No credentials or tokens are included in this report.
