import { useEffect, useState } from 'react'
import { Activity, AlertTriangle, Bike, Clock3, Gauge, RefreshCw, Wrench } from 'lucide-react'
import { isAxiosError } from 'axios'
import { getKpiReport, type KpiReport, type KpiSeason } from '../api/kpis'
import { canViewKpis } from '../auth/roles'
import { useAuth } from '../auth/useAuth'

const today = new Date().toISOString().slice(0, 10)
const initialPeriod = { from: today, to: today, season: 'CUSTOM' as KpiSeason }

function MetricCard({
  label,
  value,
  target,
  detail,
  icon: Icon,
  status,
}: {
  label: string
  value: string
  target?: string
  detail: string
  icon: typeof Activity
  status?: 'good' | 'bad'
}) {
  const badge = status === undefined
    ? 'border-slate-200 bg-slate-50 text-slate-500'
    : status === 'good'
      ? 'border-emerald-200 bg-emerald-50 text-emerald-700'
      : 'border-rose-200 bg-rose-50 text-rose-700'

  return (
    <article className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm shadow-slate-900/[0.03]">
      <div className="flex items-start justify-between gap-3">
        <div>
          <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">{label}</p>
          <p className="mt-3 text-3xl font-semibold tracking-tight text-slate-900">{value}</p>
        </div>
        <span className="grid h-10 w-10 place-items-center rounded-xl bg-sky-50 text-sky-700">
          <Icon className="h-5 w-5" aria-hidden="true" />
        </span>
      </div>
      <div className="mt-4 flex min-h-7 flex-wrap items-center gap-2">
        {target && <span className="rounded-full border border-slate-200 px-2.5 py-1 text-[11px] font-semibold text-slate-600">{target}</span>}
        {status !== undefined && (
          <span className={`rounded-full border px-2.5 py-1 text-[11px] font-semibold ${badge}`}>
            {status === 'good' ? 'Meets target' : 'Outside target'}
          </span>
        )}
      </div>
      <p className="mt-3 text-xs leading-5 text-slate-500">{detail}</p>
    </article>
  )
}

function formatNumber(value: number | null, digits = 1): string {
  return value === null ? '—' : new Intl.NumberFormat(undefined, { maximumFractionDigits: digits }).format(value)
}

function apiError(error: unknown): string {
  if (isAxiosError(error)) {
    if (error.response?.status === 403) return 'Esta área está disponível apenas para gestores municipais e administradores.'
    return error.response?.data?.detail ?? 'Não foi possível carregar as métricas.'
  }
  return 'Não foi possível carregar as métricas.'
}

export default function KpisPage() {
  const { account } = useAuth()
  const [formPeriod, setFormPeriod] = useState(initialPeriod)
  const [queryPeriod, setQueryPeriod] = useState(initialPeriod)
  const [report, setReport] = useState<KpiReport | null>(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [refreshedAt, setRefreshedAt] = useState('')

  useEffect(() => {
    if (!canViewKpis(account)) {
      setLoading(false)
      return
    }
    let active = true
    const refresh = async () => {
      try {
        const nextReport = await getKpiReport(queryPeriod.from, queryPeriod.to, queryPeriod.season)
        if (active) {
          setReport(nextReport)
          setError('')
          setRefreshedAt(new Date().toLocaleTimeString())
        }
      } catch (requestError) {
        if (active) setError(apiError(requestError))
      } finally {
        if (active) setLoading(false)
      }
    }
    setLoading(true)
    void refresh()
    const timer = window.setInterval(() => void refresh(), 30_000)
    return () => {
      active = false
      window.clearInterval(timer)
    }
  }, [account, queryPeriod])

  if (!canViewKpis(account)) {
    return (
      <section className="mx-auto max-w-3xl rounded-2xl border border-amber-200 bg-amber-50 p-6 text-sm text-amber-900">
        <div className="flex items-center gap-2 font-semibold"><AlertTriangle className="h-4 w-4" /> Acesso reservado</div>
        <p className="mt-2">Esta área está disponível apenas para gestores municipais e administradores.</p>
      </section>
    )
  }

  const technical = report?.technicalMetrics
  const applyPeriod = () => setQueryPeriod(formPeriod)
  const selectHighSeason = () => {
    const year = Number(formPeriod.from.slice(0, 4)) || new Date().getFullYear()
    const next = { from: `${year}-06-15`, to: `${year}-09-15`, season: 'HIGH' as KpiSeason }
    setFormPeriod(next)
    setQueryPeriod(next)
  }

  return (
    <div className="space-y-7">
      <section className="overflow-hidden rounded-3xl bg-[#101b2b] text-white shadow-xl shadow-slate-900/10">
        <div className="flex flex-col gap-6 px-6 py-7 sm:px-8 lg:flex-row lg:items-end lg:justify-between">
          <div className="max-w-2xl">
            <p className="text-[11px] font-bold uppercase tracking-[0.2em] text-sky-300">CoastLine · Monitoring</p>
            <h1 className="mt-2 text-3xl font-semibold tracking-tight">KPIs & service health</h1>
            <p className="mt-2 text-sm leading-6 text-slate-300">Fleet performance and technical SLOs for the selected period.</p>
          </div>
          <div className="flex flex-wrap items-end gap-3">
            <label className="text-xs font-medium text-slate-300">
              Season
              <select value={formPeriod.season} onChange={(event) => setFormPeriod({ ...formPeriod, season: event.target.value as KpiSeason })}
                className="mt-1.5 block rounded-xl border border-white/15 bg-white/10 px-3 py-2.5 text-sm text-white outline-none focus:border-sky-300">
                <option className="text-slate-900" value="CUSTOM">Custom period</option>
                <option className="text-slate-900" value="LOW">Low season</option>
                <option className="text-slate-900" value="MID">Mid season</option>
                <option className="text-slate-900" value="HIGH">High season</option>
                <option className="text-slate-900" value="EVENT">Special event</option>
              </select>
            </label>
            <label className="text-xs font-medium text-slate-300">
              From
              <input type="date" value={formPeriod.from} onChange={(event) => setFormPeriod({ ...formPeriod, from: event.target.value })}
                className="mt-1.5 block rounded-xl border border-white/15 bg-white/10 px-3 py-2 text-sm text-white outline-none focus:border-sky-300" />
            </label>
            <label className="text-xs font-medium text-slate-300">
              To
              <input type="date" value={formPeriod.to} onChange={(event) => setFormPeriod({ ...formPeriod, to: event.target.value })}
                className="mt-1.5 block rounded-xl border border-white/15 bg-white/10 px-3 py-2 text-sm text-white outline-none focus:border-sky-300" />
            </label>
            <button type="button" onClick={applyPeriod} disabled={!formPeriod.from || !formPeriod.to}
              className="rounded-xl bg-sky-400 px-4 py-2.5 text-sm font-semibold text-slate-950 transition hover:bg-sky-300 disabled:opacity-50">
              Apply
            </button>
            <button type="button" onClick={selectHighSeason} className="rounded-xl border border-white/20 px-3 py-2.5 text-xs font-semibold text-white hover:bg-white/10">
              High-season dates
            </button>
          </div>
        </div>
      </section>

      {error && <div role="alert" className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800">{error}</div>}

      {!error && report && !report.historyComplete && (
        <div role="status" className="flex gap-3 rounded-2xl border border-amber-200 bg-amber-50 px-4 py-4 text-sm text-amber-950">
          <AlertTriangle className="mt-0.5 h-5 w-5 shrink-0" aria-hidden="true" />
          <div>
            <p className="font-semibold">Only part of this period may have fleet history.</p>
            <p className="mt-1 leading-5">Recorded status history starts {report.historyAvailableFrom ? new Date(report.historyAvailableFrom).toLocaleString() : 'after the application starts recording changes'}. Available KPIs use recorded data from that point up to the end of the selected period, or now for today. Earlier time is excluded.</p>
          </div>
        </div>
      )}

      <section aria-labelledby="business-kpis-heading">
        <div className="mb-3 flex items-end justify-between gap-3">
          <div>
            <h2 id="business-kpis-heading" className="text-lg font-semibold text-slate-900">Business KPIs</h2>
            <p className="mt-1 text-xs text-slate-500">{queryPeriod.from} to {queryPeriod.to} · {queryPeriod.season.replace('_', ' ').toLowerCase()}</p>
          </div>
          {loading && <span className="text-xs text-slate-400">Loading…</span>}
        </div>
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <MetricCard label="Fleet utilization" value={report?.utilizationPercent === null || report?.utilizationPercent === undefined ? '—' : `${formatNumber(report.utilizationPercent)}%`} detail="Time in use as a share of active fleet time." icon={Bike} />
          <MetricCard label="Availability vs SLA" value={report?.availabilityPercent === null || report?.availabilityPercent === undefined ? '—' : `${formatNumber(report.availabilityPercent)}%`} target={report ? `Target ≥ ${report.availabilityTargetPercent}%` : undefined} status={report?.availabilityPercent == null ? undefined : report.availabilityPercent >= report.availabilityTargetPercent ? 'good' : 'bad'} detail="Available vehicle time divided by active fleet time." icon={Gauge} />
          <MetricCard label="Trips per day" value={formatNumber(report?.tripsPerDay ?? null)} detail="Completed trips counted from transitions out of IN_USE." icon={Activity} />
          <MetricCard label="Average repair time" value={report?.averageRepairHours == null ? '—' : `${formatNumber(report.averageRepairHours)} h`} detail="Completed MAINTENANCE-to-AVAILABLE intervals." icon={Wrench} />
        </div>
      </section>

      <section aria-labelledby="technical-metrics-heading">
        <div className="mb-3 flex flex-wrap items-end justify-between gap-3">
          <div>
            <h2 id="technical-metrics-heading" className="text-lg font-semibold text-slate-900">Technical metrics</h2>
            <p className="mt-1 text-xs text-slate-500">Observed since the backend started · refreshed every 30 seconds</p>
          </div>
          <span className="inline-flex items-center gap-1.5 text-xs text-slate-400"><RefreshCw className="h-3.5 w-3.5" /> Updated {refreshedAt || '—'}</span>
        </div>
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
          <MetricCard label="Booking API p95 latency" value={technical?.apiP95Millis == null ? '—' : `${formatNumber(technical.apiP95Millis)} ms`} target={technical ? `SLO1 < ${technical.apiP95TargetMillis} ms` : undefined} status={technical?.apiP95Millis == null ? undefined : technical.apiP95Millis < technical.apiP95TargetMillis ? 'good' : 'bad'} detail={`${technical?.apiRequestCount ?? 0} valid POST /api/bookings requests observed.`} icon={Clock3} />
          <MetricCard label="Booking API 5xx rate" value={technical?.http5xxRatePercent == null ? '—' : `${formatNumber(technical.http5xxRatePercent, 2)}%`} target={technical ? `SLO3 < ${technical.http5xxRateTargetPercent}%` : undefined} status={technical?.http5xxRatePercent == null ? undefined : technical.http5xxRatePercent < technical.http5xxRateTargetPercent ? 'good' : 'bad'} detail="5xx responses among valid POST /api/bookings requests." icon={Activity} />
          <MetricCard label="Telemetry lag p95" value={technical?.telemetryLagP95Seconds == null ? '—' : `${formatNumber(technical.telemetryLagP95Seconds, 2)} s`} target={technical ? `SLO2 < ${technical.telemetryLagP95TargetSeconds} s` : undefined} status={technical?.telemetryLagP95Seconds == null ? undefined : technical.telemetryLagP95Seconds < technical.telemetryLagP95TargetSeconds ? 'good' : 'bad'} detail={`${technical?.telemetrySampleCount ?? 0} telemetry readings measured.`} icon={Activity} />
        </div>
      </section>
    </div>
  )
}
