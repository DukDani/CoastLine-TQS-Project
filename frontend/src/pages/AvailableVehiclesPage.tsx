import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { Bike, MapPin } from 'lucide-react'
import { getAvailableVehicles } from '../api/rides'
import type { ReservableVehicle } from '../api/vehicles'

export default function AvailableVehiclesPage() {
  const [vehicles, setVehicles] = useState<ReservableVehicle[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(false)

  useEffect(() => {
    let active = true
    getAvailableVehicles()
      .then((available) => { if (active) setVehicles(available) })
      .catch(() => { if (active) setError(true) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [])

  return (
    <section className="space-y-6">
      <header>
        <p className="text-[11px] font-bold uppercase tracking-[0.2em] text-sky-700">CoastLine · Public catalogue</p>
        <h1 className="mt-2 text-3xl font-semibold tracking-tight text-slate-900">Vehicles available to reserve</h1>
        <p className="mt-2 text-sm text-slate-600">Only vehicles currently available for a ride are shown.</p>
      </header>
      <div className="flex justify-end gap-2 text-sm font-semibold">
        <Link className="rounded-lg bg-sky-700 px-4 py-2 text-white hover:bg-sky-800" to="/signup">Sign up to ride</Link>
        <Link className="rounded-lg border border-slate-200 px-4 py-2 text-slate-700 hover:bg-slate-50" to="/login">Log in</Link>
      </div>
      {error && <p role="alert" className="rounded-xl bg-rose-50 p-4 text-sm text-rose-800">The available vehicles could not be loaded.</p>}
      {loading ? <p className="rounded-xl border border-slate-200 bg-white p-5 text-sm text-slate-500">Loading available vehicles…</p> : (
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3" data-testid="available-vehicles">
          {vehicles.map((vehicle) => (
            <article key={vehicle.code} className="flex items-center gap-4 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <span className="grid h-11 w-11 place-items-center rounded-xl bg-sky-50 text-sky-700"><Bike className="h-5 w-5" aria-hidden="true" /></span>
              <div><h2 className="font-mono font-semibold text-slate-900">{vehicle.code}</h2><p className="mt-1 text-xs capitalize text-slate-500">{vehicle.type.replaceAll('_', ' ').toLowerCase()}</p><p className="mt-2 flex items-center gap-1 text-xs text-slate-600"><MapPin className="h-3.5 w-3.5" />{vehicle.hubCode ?? 'Away from hub'}</p></div>
            </article>
          ))}
          {vehicles.length === 0 && !error && <p className="col-span-full rounded-xl border border-dashed border-slate-300 p-8 text-center text-sm text-slate-500">No vehicles are available right now.</p>}
        </div>
      )}
    </section>
  )
}
