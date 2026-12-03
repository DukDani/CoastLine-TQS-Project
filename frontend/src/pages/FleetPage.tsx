import { useEffect, useState, type ReactNode } from 'react'
import { Activity, Bike, CircleCheck, MapPin, Search, Wrench } from 'lucide-react'
import { isAxiosError } from 'axios'
import { getVehicles, updateVehicleStatus, type Vehicle, type VehicleStatus } from '../api/vehicles'
import { canOperateFleet } from '../auth/roles'
import { useAuth } from '../auth/useAuth'

const POLL_MS = 5_000

const statusStyle: Record<VehicleStatus, string> = {
  AVAILABLE: 'border-emerald-200 bg-emerald-50 text-emerald-800',
  RESERVED: 'border-sky-200 bg-sky-50 text-sky-800',
  IN_USE: 'border-indigo-200 bg-indigo-50 text-indigo-800',
  MAINTENANCE: 'border-amber-200 bg-amber-50 text-amber-800',
  RETIRED: 'border-slate-200 bg-slate-100 text-slate-700',
  INACTIVE: 'border-zinc-200 bg-zinc-100 text-zinc-600',
}

const operatorTransitions: Record<VehicleStatus, VehicleStatus[]> = {
  AVAILABLE: ['MAINTENANCE', 'INACTIVE'],
  RESERVED: ['AVAILABLE'],
  IN_USE: ['MAINTENANCE'],
  MAINTENANCE: ['AVAILABLE', 'RETIRED'],
  RETIRED: [],
  INACTIVE: ['AVAILABLE', 'RETIRED'],
}

type Feedback = { code: string; message: string; isError: boolean }

function batteryColor(level: number): string {
  if (level < 15) return 'bg-rose-500'
  if (level < 40) return 'bg-amber-500'
  return 'bg-emerald-500'
}

function StatusBadge({ status }: { status: VehicleStatus }) {
  return (
    <span className={`inline-flex items-center gap-1.5 rounded-full border px-2.5 py-1 text-[11px] font-semibold tracking-wide ${statusStyle[status]}`}>
      <span className="h-1.5 w-1.5 rounded-full bg-current" aria-hidden="true" />
      {status.replace('_', ' ')}
    </span>
  )
}

function BatteryLevel({ level, compact = false }: { level: number; compact?: boolean }) {
  return (
    <div className={compact ? 'w-full' : 'flex min-w-32 items-center gap-3'}>
      <div className="h-2 flex-1 overflow-hidden rounded-full bg-slate-100">
        <div
          className={`h-full rounded-full transition-[width] duration-500 ${batteryColor(level)}`}
          style={{ width: `${level}%` }}
        />
      </div>
      <span className="w-10 text-right text-xs font-semibold tabular-nums text-slate-700">{level}%</span>
    </div>
  )
}

function VehicleActions({
  vehicle,
  selectedStatus,
  saving,
  feedback,
  onSelect,
  onSave,
}: {
  vehicle: Vehicle
  selectedStatus: VehicleStatus | ''
  saving: boolean
  feedback?: Feedback
  onSelect: (status: VehicleStatus | '') => void
  onSave: () => void
}) {
  const transitions = operatorTransitions[vehicle.status]

  if (transitions.length === 0) {
    return <span className="text-xs text-slate-400">No actions available</span>
  }

  return (
    <div className="space-y-1.5">
      <div className="flex items-center gap-2">
        <select
          aria-label={`New status for ${vehicle.code}`}
          className="min-w-0 flex-1 rounded-lg border border-slate-200 bg-white px-2.5 py-2 text-xs text-slate-700 outline-none transition focus:border-sky-500 focus:ring-2 focus:ring-sky-100"
          value={selectedStatus}
          disabled={saving}
          onChange={(event) => onSelect(event.target.value as VehicleStatus | '')}
        >
          <option value="">Change status</option>
          {transitions.map((status) => <option key={status} value={status}>{status.replace('_', ' ')}</option>)}
        </select>
        <button
          type="button"
          className="shrink-0 rounded-lg bg-slate-900 px-3 py-2 text-xs font-semibold text-white transition hover:bg-slate-700 disabled:cursor-not-allowed disabled:bg-slate-200 disabled:text-slate-400"
          disabled={!selectedStatus || saving}
          onClick={onSave}
        >
          {saving ? 'Saving…' : 'Save'}
        </button>
      </div>
      {feedback && (
        <p role={feedback.isError ? 'alert' : 'status'} className={`text-xs ${feedback.isError ? 'text-rose-700' : 'text-emerald-700'}`}>
          {feedback.message}
        </p>
      )}
    </div>
  )
}

function MetricCard({
  label,
  value,
  description,
  icon,
  tone,
}: {
  label: string
  value: number
  description: string
  icon: ReactNode
  tone: string
}) {
  return (
    <article className="rounded-2xl border border-slate-200/80 bg-white p-4 shadow-[0_2px_10px_rgba(15,23,42,0.03)] sm:p-5">
      <div className="flex items-start justify-between gap-3">
        <div>
          <p className="text-xs font-medium text-slate-500">{label}</p>
          <p className="mt-2 text-3xl font-semibold tracking-tight text-slate-900">{value}</p>
        </div>
        <div className={`rounded-xl p-2.5 ${tone}`} aria-hidden="true">{icon}</div>
      </div>
      <p className="mt-3 text-xs text-slate-500">{description}</p>
    </article>
  )
}

/** 401/403 mean the session or the role, not the vehicle (US1.2). */
function statusErrorMessage(error: unknown): string {
  if (isAxiosError(error)) {
    if (error.response?.status === 401) return 'Your session has expired. Log in again.'
    if (error.response?.status === 403) return 'Only operators can change vehicle states.'
  }
  return 'Status could not be changed. Refresh the fleet and try again.'
}

export default function FleetPage() {
  const { account } = useAuth()
  // Changing a state is an operator action (US1.2): everyone else only sees the fleet.
  const canManage = canOperateFleet(account)
  const [vehicles, setVehicles] = useState<Vehicle[]>([])
  const [error, setError] = useState<string | null>(null)
  const [loading, setLoading] = useState(true)
  const [selectedStatus, setSelectedStatus] = useState<Record<string, VehicleStatus | ''>>({})
  const [savingCode, setSavingCode] = useState<string | null>(null)
  const [statusFeedback, setStatusFeedback] = useState<Feedback | null>(null)
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState<VehicleStatus | 'ALL'>('ALL')

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      try {
        const data = await getVehicles()
        if (!cancelled) {
          setVehicles(data)
          setError(null)
        }
      } catch {
        if (!cancelled) setError('Could not load the fleet. Is the backend running?')
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    load()
    const id = setInterval(load, POLL_MS)
    return () => {
      cancelled = true
      clearInterval(id)
    }
  }, [])

  async function saveStatus(vehicle: Vehicle) {
    const nextStatus = selectedStatus[vehicle.code]
    if (!nextStatus) return

    setSavingCode(vehicle.code)
    setStatusFeedback(null)
    try {
      const updated = await updateVehicleStatus(vehicle.code, nextStatus)
      setVehicles((current) => current.map((item) => (item.code === updated.code ? updated : item)))
      setSelectedStatus((current) => ({ ...current, [vehicle.code]: '' }))
      setStatusFeedback({ code: vehicle.code, message: `Status changed to ${updated.status.replace('_', ' ')}.`, isError: false })
    } catch (error) {
      setStatusFeedback({ code: vehicle.code, message: statusErrorMessage(error), isError: true })
    } finally {
      setSavingCode(null)
    }
  }

  const normalizedSearch = search.trim().toLowerCase()
  const filteredVehicles = vehicles.filter((vehicle) => {
    const matchesStatus = statusFilter === 'ALL' || vehicle.status === statusFilter
    const searchable = `${vehicle.code} ${vehicle.type} ${vehicle.hubCode ?? ''}`.toLowerCase()
    return matchesStatus && searchable.includes(normalizedSearch)
  })
  const availableCount = vehicles.filter((vehicle) => vehicle.status === 'AVAILABLE').length
  const inUseCount = vehicles.filter((vehicle) => vehicle.status === 'IN_USE').length
  const maintenanceCount = vehicles.filter((vehicle) => vehicle.status === 'MAINTENANCE').length

  const renderActions = (vehicle: Vehicle) => (
    <VehicleActions
      vehicle={vehicle}
      selectedStatus={selectedStatus[vehicle.code] ?? ''}
      saving={savingCode === vehicle.code}
      feedback={statusFeedback?.code === vehicle.code ? statusFeedback : undefined}
      onSelect={(status) => {
        setSelectedStatus((current) => ({ ...current, [vehicle.code]: status }))
        setStatusFeedback(null)
      }}
      onSave={() => saveStatus(vehicle)}
    />
  )

  return (
    <section className="space-y-6 sm:space-y-8">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
        <div>
          <p className="mb-2 text-[11px] font-bold uppercase tracking-[0.2em] text-sky-700">Fleet operations</p>
          <h1 className="text-3xl font-semibold tracking-tight text-slate-950 sm:text-4xl">Fleet overview</h1>
          <p className="mt-2 max-w-xl text-sm leading-6 text-slate-500">
            Monitor vehicle health and manage operational status from one place.
          </p>
        </div>
        <div className="inline-flex w-fit items-center gap-2 rounded-full border border-emerald-200 bg-white px-3 py-2 text-xs font-medium text-slate-600 shadow-sm">
          <span className="relative flex h-2.5 w-2.5">
            <span className="absolute inline-flex h-full w-full animate-ping rounded-full bg-emerald-400 opacity-50" />
            <span className="relative inline-flex h-2.5 w-2.5 rounded-full bg-emerald-500" />
          </span>
          Live telemetry <span className="text-slate-300">·</span> 
        </div>
      </div>

      {error && (
        <p role="alert" className="rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-800">
          {error}
        </p>
      )}

      <div className="grid grid-cols-2 gap-3 xl:grid-cols-4 sm:gap-4">
        <MetricCard label="Total fleet" value={vehicles.length} description="Registered vehicles" icon={<Bike className="h-5 w-5" />} tone="bg-sky-50 text-sky-700" />
        <MetricCard label="Available" value={availableCount} description="Ready for a trip" icon={<CircleCheck className="h-5 w-5" />} tone="bg-emerald-50 text-emerald-700" />
        <MetricCard label="In use" value={inUseCount} description="Currently on a trip" icon={<Activity className="h-5 w-5" />} tone="bg-indigo-50 text-indigo-700" />
        <MetricCard label="Maintenance" value={maintenanceCount} description="Needs operator attention" icon={<Wrench className="h-5 w-5" />} tone="bg-amber-50 text-amber-700" />
      </div>

      <section className="overflow-hidden rounded-2xl border border-slate-200/80 bg-white shadow-[0_8px_30px_rgba(15,23,42,0.04)]">
        <div className="flex flex-col gap-4 border-b border-slate-100 p-4 sm:p-5 lg:flex-row lg:items-center lg:justify-between">
          <div>
            <h2 className="text-base font-semibold text-slate-900">Vehicles</h2>
            <p className="mt-1 text-xs text-slate-500">Showing {filteredVehicles.length} of {vehicles.length} vehicles</p>
          </div>
          <div className="flex flex-col gap-2 sm:flex-row">
            <label className="relative block sm:w-64">
              <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" aria-hidden="true" />
              <input
                type="search"
                value={search}
                onChange={(event) => setSearch(event.target.value)}
                placeholder="Search code, type or hub"
                aria-label="Search vehicles"
                className="w-full rounded-xl border border-slate-200 bg-slate-50 py-2.5 pl-9 pr-3 text-sm text-slate-700 outline-none transition placeholder:text-slate-400 focus:border-sky-500 focus:bg-white focus:ring-4 focus:ring-sky-50"
              />
            </label>
            <label className="relative block sm:w-44">
              <select
                value={statusFilter}
                onChange={(event) => setStatusFilter(event.target.value as VehicleStatus | 'ALL')}
                aria-label="Filter by status"
                className="w-full appearance-none rounded-xl border border-slate-200 bg-slate-50 px-3 py-2.5 pr-8 text-sm text-slate-700 outline-none transition focus:border-sky-500 focus:bg-white focus:ring-4 focus:ring-sky-50"
              >
                <option value="ALL">All statuses</option>
                {Object.keys(operatorTransitions).map((status) => <option key={status} value={status}>{status.replace('_', ' ')}</option>)}
              </select>
              <span className="pointer-events-none absolute right-3 top-1/2 -translate-y-1/2 text-xs text-slate-400">⌄</span>
            </label>
          </div>
        </div>

        {loading ? (
          <div className="space-y-3 p-5" aria-label="Loading fleet">
            <div className="h-10 animate-pulse rounded-lg bg-slate-100" />
            <div className="h-14 animate-pulse rounded-lg bg-slate-50" />
            <div className="h-14 animate-pulse rounded-lg bg-slate-50" />
          </div>
        ) : filteredVehicles.length === 0 ? (
          <div className="px-5 py-14 text-center">
            <div className="mx-auto mb-3 grid h-11 w-11 place-items-center rounded-full bg-slate-100 text-slate-500">
              <Search className="h-5 w-5" aria-hidden="true" />
            </div>
            <p className="font-medium text-slate-800">No vehicles found</p>
            <p className="mt-1 text-sm text-slate-500">Try changing the search or status filter.</p>
          </div>
        ) : (
          <>
            <div className="hidden overflow-x-auto lg:block">
              <table className="w-full min-w-[980px] text-left text-sm" data-testid="fleet-table">
                <thead className="bg-slate-50 text-[10px] font-semibold uppercase tracking-[0.14em] text-slate-500">
                  <tr>
                    <th scope="col" className="px-5 py-3.5">Vehicle</th>
                    <th scope="col" className="px-4 py-3.5">Status</th>
                    <th scope="col" className="px-4 py-3.5">Battery</th>
                    <th scope="col" className="px-4 py-3.5">Hub</th>
                    <th scope="col" className="px-4 py-3.5">Lock</th>
                    {canManage && <th scope="col" className="px-5 py-3.5">Manage</th>}
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {filteredVehicles.map((vehicle) => (
                    <tr key={vehicle.code} className="transition hover:bg-slate-50/70">
                      <td className="px-5 py-4">
                        <div className="flex items-center gap-3">
                          <div className="grid h-9 w-9 shrink-0 place-items-center rounded-xl bg-sky-50 text-sky-700">
                            <Bike className="h-4 w-4" aria-hidden="true" />
                          </div>
                          <div>
                            <p className="font-mono text-sm font-semibold text-slate-900">{vehicle.code}</p>
                            <p className="mt-0.5 text-xs capitalize text-slate-500">{vehicle.type.replace('_', ' ').toLowerCase()}</p>
                          </div>
                        </div>
                      </td>
                      <td className="px-4 py-4">
                        <div className="space-y-1.5"><StatusBadge status={vehicle.status} />
                          {vehicle.fault && <p className="max-w-40 truncate text-[10px] font-medium text-rose-700" title={vehicle.fault}>Fault reported</p>}
                        </div>
                      </td>
                      <td className="px-4 py-4"><BatteryLevel level={vehicle.batteryLevel} /></td>
                      <td className="px-4 py-4">
                        <span className="inline-flex items-center gap-1.5 text-xs text-slate-600">
                          <MapPin className="h-3.5 w-3.5 text-slate-400" aria-hidden="true" />
                          {vehicle.hubCode ?? 'Away from hub'}
                        </span>
                      </td>
                      <td className="px-4 py-4">
                        <span className={`inline-flex items-center gap-1.5 text-xs font-medium ${vehicle.locked ? 'text-slate-600' : 'text-sky-700'}`}>
                          <span className={`h-1.5 w-1.5 rounded-full ${vehicle.locked ? 'bg-slate-400' : 'bg-sky-500'}`} />
                          {vehicle.locked ? 'Locked' : 'Unlocked'}
                        </span>
                      </td>
                      {canManage && <td className="w-64 px-5 py-3">{renderActions(vehicle)}</td>}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <div className="grid gap-3 p-3 sm:grid-cols-2 sm:p-4 lg:hidden">
              {filteredVehicles.map((vehicle) => (
                <article key={vehicle.code} className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
                  <div className="flex items-start justify-between gap-3">
                    <div className="flex items-center gap-3">
                      <div className="grid h-10 w-10 shrink-0 place-items-center rounded-xl bg-sky-50 text-sky-700">
                        <Bike className="h-5 w-5" aria-hidden="true" />
                      </div>
                      <div>
                        <p className="font-mono text-sm font-semibold text-slate-900">{vehicle.code}</p>
                        <p className="mt-0.5 text-xs capitalize text-slate-500">{vehicle.type.replace('_', ' ').toLowerCase()}</p>
                      </div>
                    </div>
                    <StatusBadge status={vehicle.status} />
                  </div>
                    <div className="mt-4 space-y-3 border-t border-slate-100 pt-3">
                      {vehicle.fault && <p className="rounded-lg bg-rose-50 px-3 py-2 text-xs text-rose-800" title={vehicle.fault}>Fault reported: {vehicle.fault}</p>}
                    <div className="flex items-center justify-between gap-4">
                      <span className="inline-flex items-center gap-1.5 text-xs text-slate-500">
                        <MapPin className="h-3.5 w-3.5" aria-hidden="true" />{vehicle.hubCode ?? 'Away from hub'}
                      </span>
                      <span className={`text-xs font-medium ${vehicle.locked ? 'text-slate-500' : 'text-sky-700'}`}>
                        {vehicle.locked ? 'Locked' : 'Unlocked'}
                      </span>
                    </div>
                    <BatteryLevel level={vehicle.batteryLevel} compact />
                    {canManage && <div className="border-t border-slate-100 pt-3">{renderActions(vehicle)}</div>}
                  </div>
                </article>
              ))}
            </div>
          </>
        )}
      </section>
    </section>
  )
}
