import { useEffect, useState } from 'react'
import { getVehicles, type Vehicle, type VehicleStatus } from '../api/vehicles'

const POLL_MS = 5_000

const statusStyle: Record<VehicleStatus, string> = {
  AVAILABLE: 'bg-emerald-100 text-emerald-800',
  RESERVED: 'bg-sky-100 text-sky-800',
  IN_USE: 'bg-indigo-100 text-indigo-800',
  MAINTENANCE: 'bg-amber-100 text-amber-800',
  RETIRED: 'bg-slate-200 text-slate-700',
  INACTIVE: 'bg-zinc-100 text-zinc-600',
}

function batteryColor(level: number): string {
  if (level < 15) return 'bg-red-500'
  if (level < 40) return 'bg-amber-500'
  return 'bg-emerald-500'
}

export default function FleetPage() {
  const [vehicles, setVehicles] = useState<Vehicle[]>([])
  const [error, setError] = useState<string | null>(null)
  const [loading, setLoading] = useState(true)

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

  return (
    <section>
      <h1 className="mb-1 text-2xl font-semibold">Fleet overview</h1>
      <p className="mb-4 text-sm text-slate-600">
        Live vehicle state from fleet telemetry (refreshes every {POLL_MS / 1000}s).
      </p>

      {error && (
        <p role="alert" className="mb-4 rounded border border-red-200 bg-red-50 p-3 text-sm text-red-800">
          {error}
        </p>
      )}

      {loading ? (
        <p className="text-slate-500">Loading…</p>
      ) : (
        <div className="overflow-x-auto rounded-lg border border-slate-200 bg-white">
          <table className="w-full text-left text-sm" data-testid="fleet-table">
            <thead className="bg-slate-100 text-xs uppercase text-slate-600">
              <tr>
                <th scope="col" className="px-4 py-2">Vehicle</th>
                <th scope="col" className="px-4 py-2">Type</th>
                <th scope="col" className="px-4 py-2">Status</th>
                <th scope="col" className="px-4 py-2">Battery</th>
                <th scope="col" className="px-4 py-2">Lock</th>
                <th scope="col" className="px-4 py-2">Hub</th>
              </tr>
            </thead>
            <tbody>
              {vehicles.map((v) => (
                <tr key={v.code} className="border-t border-slate-100">
                  <td className="px-4 py-2 font-mono">{v.code}</td>
                  <td className="px-4 py-2">{v.type.replace('_', '-').toLowerCase()}</td>
                  <td className="px-4 py-2">
                    <span className={`rounded px-2 py-0.5 text-xs font-medium ${statusStyle[v.status]}`}>
                      {v.status}
                    </span>
                  </td>
                  <td className="px-4 py-2">
                    <div className="flex items-center gap-2">
                      <div
                        className="h-2 w-24 rounded bg-slate-200"
                        role="meter"
                        aria-label={`Battery of ${v.code}`}
                        aria-valuemin={0}
                        aria-valuemax={100}
                        aria-valuenow={v.batteryLevel}
                      >
                        <div
                          className={`h-2 rounded ${batteryColor(v.batteryLevel)}`}
                          style={{ width: `${v.batteryLevel}%` }}
                        />
                      </div>
                      <span className="tabular-nums">{v.batteryLevel}%</span>
                    </div>
                  </td>
                  <td className="px-4 py-2">{v.locked ? 'Locked' : 'Unlocked'}</td>
                  <td className="px-4 py-2">{v.hubCode ?? '—'}</td>
                </tr>
              ))}
              {vehicles.length === 0 && (
                <tr>
                  <td colSpan={6} className="px-4 py-6 text-center text-slate-500">
                    No vehicles registered.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      )}
    </section>
  )
}
