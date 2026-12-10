import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { isAxiosError } from 'axios'
import { Bike, Building2, RefreshCw, Wrench } from 'lucide-react'
import { getHubFleetStatus, registerHub, registerVehicle, type HubFleetStatus } from '../api/operations'
import type { VehicleType } from '../api/vehicles'
import { canOperateFleet } from '../auth/roles'
import { useAuth } from '../auth/useAuth'

const statuses = ['AVAILABLE', 'RESERVED', 'IN_USE', 'MAINTENANCE', 'RETIRED', 'INACTIVE'] as const
const vehicleTypes: VehicleType[] = ['E_BIKE', 'E_SCOOTER', 'CARGO_BIKE', 'ADAPTED_BIKE']
const inputClass = 'w-full rounded-xl border border-slate-200 bg-white px-3.5 py-3 text-sm text-slate-800 outline-none transition focus:border-sky-500 focus:ring-4 focus:ring-sky-100'
const labelClass = 'block space-y-2 text-xs font-semibold text-slate-600'
const buttonClass = 'inline-flex items-center justify-center gap-2 rounded-xl bg-slate-900 px-4 py-3 text-sm font-semibold text-white transition hover:bg-slate-700 disabled:cursor-not-allowed disabled:bg-slate-300'

function message(error: unknown): string {
  if (isAxiosError(error)) {
    const status = error.response?.status
    if (status === 401) return 'A sessão expirou. Inicia sessão novamente.'
    if (status === 403) return 'Não tens permissões para esta operação.'
    if (status === 409) return 'Já existe um registo com esse código.'
    const detail = (error.response?.data as { detail?: string } | undefined)?.detail
    if (detail) return detail
  }
  return 'Não foi possível concluir a operação. Confirma os dados e tenta novamente.'
}

export default function OperationsPage() {
  const { account } = useAuth()
  const [hubs, setHubs] = useState<HubFleetStatus[]>([])
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)

  const refresh = useCallback(async (reportError = true) => {
    setLoading(true)
    try {
      setHubs(await getHubFleetStatus())
      setError(null)
    } catch (reason) {
      if (reportError) setError(message(reason))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => { void refresh() }, [refresh])

  if (!canOperateFleet(account)) {
    return <section className="mx-auto max-w-3xl rounded-3xl border border-slate-200 bg-white p-8 text-center shadow-sm">
      <Wrench className="mx-auto h-8 w-8 text-sky-600" />
      <h1 className="mt-4 text-xl font-semibold">Fleet operations</h1>
      <p className="mt-2 text-sm text-slate-500">Esta área está disponível para operadores e administradores.</p>
    </section>
  }

  async function submitHub(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    setBusy(true)
    setError(null)
    setNotice(null)
    try {
      await registerHub({
        code: String(form.get('code')).trim().toUpperCase(),
        name: String(form.get('name')).trim(),
        latitude: Number(form.get('latitude')),
        longitude: Number(form.get('longitude')),
        capacity: Number(form.get('capacity')),
      })
      formElement.reset()
      setNotice('Hub registado com sucesso.')
      await refresh(false)
    } catch (reason) {
      setError(message(reason))
    } finally {
      setBusy(false)
    }
  }

  async function submitVehicle(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    setBusy(true)
    setError(null)
    setNotice(null)
    try {
      await registerVehicle({
        code: String(form.get('vehicleCode')).trim().toUpperCase(),
        type: String(form.get('type')) as VehicleType,
        hubCode: String(form.get('hubCode')),
      })
      formElement.reset()
      setNotice('Veículo registado como disponível.')
      await refresh(false)
    } catch (reason) {
      setError(message(reason))
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="space-y-7">
      <header className="flex flex-wrap items-end justify-between gap-4">
        <div><p className="text-[11px] font-bold uppercase tracking-[0.2em] text-sky-700">CoastLine · Operations</p><h1 className="mt-2 text-3xl font-semibold tracking-tight text-slate-900">Fleet operations</h1><p className="mt-2 text-sm text-slate-500">Monitor hubs and register fleet assets.</p></div>
        <button type="button" className="inline-flex items-center gap-2 rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 shadow-sm hover:bg-slate-50" onClick={() => void refresh()} disabled={loading}><RefreshCw className={`h-4 w-4 ${loading ? 'animate-spin' : ''}`} />Refresh</button>
      </header>

      {error && <p role="alert" className="rounded-2xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800">{error}</p>}
      {notice && <p role="status" className="rounded-2xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">{notice}</p>}

      <section className="space-y-3">
        <div><h2 className="text-lg font-semibold text-slate-900">Fleet by hub</h2><p className="mt-1 text-sm text-slate-500">Current vehicle count in every operating state.</p></div>
        {loading ? <div className="rounded-2xl border border-slate-200 bg-white p-6 text-sm text-slate-500">Loading hub status…</div> : hubs.length === 0 ? <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-8 text-center text-sm text-slate-500">No hubs registered yet. Create the first hub below.</div> : <div className="grid gap-3 md:grid-cols-2 xl:grid-cols-3">
          {hubs.map((hub) => {
            const total = Object.values(hub.vehicles).reduce((sum, count) => sum + (count ?? 0), 0)
            const percent = hub.capacity > 0 ? Math.min(100, Math.round(total / hub.capacity * 100)) : 0
            return <article key={hub.code} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <div className="flex items-start justify-between gap-2"><div className="flex items-center gap-3"><span className="grid h-10 w-10 place-items-center rounded-xl bg-sky-50 text-sky-700"><Building2 className="h-5 w-5" /></span><div><h3 className="font-semibold text-slate-900">{hub.name}</h3><p className="mt-0.5 font-mono text-xs text-slate-500">{hub.code}</p></div></div><span className="text-xs font-semibold text-slate-600">{total}/{hub.capacity}</span></div>
              <div className="mt-4 h-2 overflow-hidden rounded-full bg-slate-100"><div className="h-full rounded-full bg-sky-500 transition-all" style={{ width: `${percent}%` }} /></div>
              <div className="mt-4 grid grid-cols-2 gap-x-3 gap-y-2">{statuses.map((status) => <div key={status} className="flex items-center justify-between text-[11px]"><span className="text-slate-500">{status.replace('_', ' ')}</span><span className="font-semibold tabular-nums text-slate-800">{hub.vehicles[status] ?? 0}</span></div>)}</div>
            </article>
          })}
        </div>}
      </section>

      <section className="grid gap-4 xl:grid-cols-2">
        <form className="space-y-4 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6" onSubmit={submitHub}>
          <div className="flex items-center gap-3"><span className="grid h-10 w-10 place-items-center rounded-xl bg-violet-50 text-violet-700"><Building2 className="h-5 w-5" /></span><div><h2 className="font-semibold text-slate-900">Register a hub</h2><p className="text-xs text-slate-500">Add a location to the fleet network.</p></div></div>
          <div className="grid gap-3 sm:grid-cols-2">
            <label className={labelClass}>Hub code<input className={inputClass} name="code" required maxLength={32} placeholder="HUB-NORTH" /></label>
            <label className={labelClass}>Name<input className={inputClass} name="name" required maxLength={100} placeholder="North Station" /></label>
            <label className={labelClass}>Latitude<input className={inputClass} name="latitude" type="number" step="any" min="-90" max="90" required placeholder="40.6405" /></label>
            <label className={labelClass}>Longitude<input className={inputClass} name="longitude" type="number" step="any" min="-180" max="180" required placeholder="-8.6538" /></label>
            <label className={`${labelClass} sm:col-span-2`}>Capacity<input className={inputClass} name="capacity" type="number" min="1" required placeholder="24" /></label>
          </div>
          <button className={buttonClass} type="submit" disabled={busy}><Building2 className="h-4 w-4" />Register hub</button>
        </form>

        <form className="space-y-4 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6" onSubmit={submitVehicle}>
          <div className="flex items-center gap-3"><span className="grid h-10 w-10 place-items-center rounded-xl bg-emerald-50 text-emerald-700"><Bike className="h-5 w-5" /></span><div><h2 className="font-semibold text-slate-900">Register a vehicle</h2><p className="text-xs text-slate-500">New vehicles start as available.</p></div></div>
          <div className="space-y-3">
            <label className={labelClass}>Vehicle code<input className={inputClass} name="vehicleCode" required maxLength={32} placeholder="EB-025" /></label>
            <label className={labelClass}>Vehicle type<select className={inputClass} name="type" required defaultValue="E_BIKE">{vehicleTypes.map((type) => <option key={type} value={type}>{type.replaceAll('_', ' ')}</option>)}</select></label>
            <label className={labelClass}>Hub<select className={inputClass} name="hubCode" required defaultValue=""><option value="" disabled>Select a hub</option>{hubs.map((hub) => <option key={hub.code} value={hub.code}>{hub.name} · {hub.code}</option>)}</select></label>
          </div>
          <button className={buttonClass} type="submit" disabled={busy || hubs.length === 0}><Bike className="h-4 w-4" />Register vehicle</button>
          {hubs.length === 0 && <p className="text-xs text-slate-500">Register a hub first so the vehicle has a valid location.</p>}
        </form>
      </section>
    </div>
  )
}
