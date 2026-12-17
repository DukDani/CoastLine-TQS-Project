import { useEffect, useState, type FormEvent } from 'react'
import { CalendarRange, Gauge, MapPinned, Pencil, Plus, Trash2, X } from 'lucide-react'
import { isAxiosError } from 'axios'
import {
  addSeasonPeriod,
  addZone,
  changeSeasonPeriod,
  changeTripRules,
  changeZone,
  changeZoneSpeedLimit,
  getTripRules,
  listHubs,
  listSeasonPeriods,
  listZones,
  putHubIntoZone,
  removeSeasonPeriod,
  seasons,
  takeHubOutOfZone,
  type Hub,
  type Season,
  type SeasonCaps,
  type SeasonPeriod,
  type SeasonPeriodInput,
  type TripRules,
  type Zone,
  type ZoneSpeedLimit,
} from '../api/seasonalRules'

const inputClass = 'w-full rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm text-slate-800 outline-none transition focus:border-sky-500 focus:ring-4 focus:ring-sky-100'
const primaryButton = 'inline-flex items-center gap-1.5 rounded-xl bg-sky-600 px-4 py-2 text-sm font-semibold text-white transition hover:bg-sky-700 disabled:opacity-50'
const quietButton = 'inline-flex items-center gap-1.5 rounded-xl border border-slate-200 px-3 py-2 text-xs font-semibold text-slate-600 transition hover:bg-slate-50'

const seasonLabel: Record<Season, string> = { LOW: 'Low', MID: 'Mid', HIGH: 'High', EVENT: 'Event' }
const seasonBadge: Record<Season, string> = {
  LOW: 'bg-slate-100 text-slate-700',
  MID: 'bg-emerald-50 text-emerald-800',
  HIGH: 'bg-amber-50 text-amber-800',
  EVENT: 'bg-fuchsia-50 text-fuchsia-800',
}
const capKey: Record<Season, keyof SeasonCaps> = { LOW: 'low', MID: 'mid', HIGH: 'high', EVENT: 'event' }
const emptyPeriod: SeasonPeriodInput = { season: 'HIGH', startsOn: '', endsOn: '', name: '' }
const s4Caps: SeasonCaps = { low: 30, mid: 40, high: 60, event: 60 }

/** The backend's problem detail (an overlap names the period it clashes with), or a generic message. */
function problemMessage(error: unknown, fallback: string): string {
  if (isAxiosError(error)) {
    if (error.response?.status === 403) return 'Esta área está disponível apenas para gestores municipais e administradores.'
    const detail = (error.response?.data as { detail?: string } | undefined)?.detail
    if (detail) return detail
  }
  return fallback
}

function SeasonBadge({ season }: { season: Season }) {
  return <span className={`rounded-full px-2.5 py-1 text-[11px] font-bold uppercase tracking-wide ${seasonBadge[season]}`}>{seasonLabel[season]}</span>
}

function CapInputs({ caps, onChange, idPrefix }: { caps: SeasonCaps, onChange: (caps: SeasonCaps) => void, idPrefix: string }) {
  return (
    <div className="grid grid-cols-4 gap-2">
      {seasons.map((season) => (
        <label key={season} htmlFor={`${idPrefix}-${season}`} className="text-[11px] font-semibold uppercase tracking-wide text-slate-500">
          {seasonLabel[season]}
          <input id={`${idPrefix}-${season}`} type="number" min={1} required value={caps[capKey[season]]}
            onChange={(event) => onChange({ ...caps, [capKey[season]]: Number(event.target.value) })}
            className={`${inputClass} mt-1`} />
        </label>
      ))}
    </div>
  )
}

function PeriodForm({ editing, onSaved, onCancel, onError }: {
  editing: SeasonPeriod | null
  onSaved: (message: string) => void
  onCancel: () => void
  onError: (message: string) => void
}) {
  const [period, setPeriod] = useState<SeasonPeriodInput>(editing ?? emptyPeriod)
  const [saving, setSaving] = useState(false)

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    setSaving(true)
    try {
      if (editing) await changeSeasonPeriod(editing.id, period)
      else await addSeasonPeriod(period)
      setPeriod(emptyPeriod)
      onSaved(editing ? `Período "${period.name}" alterado.` : `Período "${period.name}" adicionado.`)
    } catch (error) {
      onError(problemMessage(error, 'Não foi possível guardar o período.'))
    } finally {
      setSaving(false)
    }
  }

  return (
    <form onSubmit={(event) => void submit(event)} aria-label={editing ? 'Change period' : 'Add period'}
      className="grid gap-3 rounded-2xl border border-slate-200 bg-slate-50/60 p-4 sm:grid-cols-[8rem_1fr_9.5rem_9.5rem_auto] sm:items-end">
      <label className="text-xs font-medium text-slate-600">Season
        <select value={period.season} onChange={(event) => setPeriod({ ...period, season: event.target.value as Season })} className={`${inputClass} mt-1`}>
          {seasons.map((season) => <option key={season} value={season}>{seasonLabel[season]}</option>)}
        </select>
      </label>
      <label className="text-xs font-medium text-slate-600">Name
        <input required maxLength={100} value={period.name} onChange={(event) => setPeriod({ ...period, name: event.target.value })}
          placeholder="Summer 2027" className={`${inputClass} mt-1`} />
      </label>
      <label className="text-xs font-medium text-slate-600">First day
        <input type="date" required value={period.startsOn} onChange={(event) => setPeriod({ ...period, startsOn: event.target.value })} className={`${inputClass} mt-1`} />
      </label>
      <label className="text-xs font-medium text-slate-600">Last day
        <input type="date" required value={period.endsOn} min={period.startsOn || undefined}
          onChange={(event) => setPeriod({ ...period, endsOn: event.target.value })} className={`${inputClass} mt-1`} />
      </label>
      <div className="flex gap-2">
        <button type="submit" disabled={saving} className={primaryButton}>{editing ? 'Save' : <><Plus className="h-4 w-4" aria-hidden="true" /> Add</>}</button>
        {editing && <button type="button" onClick={onCancel} className={quietButton}>Cancel</button>}
      </div>
    </form>
  )
}

function ZoneCard({ zone, hubs, onChanged, onError }: {
  zone: Zone
  hubs: Hub[]
  onChanged: (message: string) => void
  onError: (message: string) => void
}) {
  const [name, setName] = useState(zone.name)
  const [caps, setCaps] = useState(zone.caps)
  const [hubToAdd, setHubToAdd] = useState('')
  const others = hubs.filter((hub) => hub.zoneCode !== zone.code)
  const full = zone.parkedNow >= zone.capToday
  const share = Math.min(100, Math.round((zone.parkedNow / zone.capToday) * 100))

  const run = async (action: () => Promise<unknown>, message: string, fallback: string) => {
    try {
      await action()
      onChanged(message)
    } catch (error) {
      onError(problemMessage(error, fallback))
    }
  }

  return (
    <article aria-label={`Zone ${zone.name}`} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm shadow-slate-900/[0.03]">
      <div className="flex items-start justify-between gap-3">
        <div>
          <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">{zone.code}</p>
          <h3 className="mt-1 text-lg font-semibold text-slate-900">{zone.name}</h3>
        </div>
        <div className="text-right">
          <p className="text-xs text-slate-500">Today · <SeasonBadge season={zone.seasonToday} /></p>
          <p className={`mt-1 text-2xl font-semibold ${full ? 'text-rose-700' : 'text-slate-900'}`}>{zone.parkedNow} / {zone.capToday}</p>
          <p className="text-[11px] text-slate-500">vehicles parked / today's cap</p>
        </div>
      </div>
      <div className="mt-3 h-2 overflow-hidden rounded-full bg-slate-100" aria-hidden="true">
        <div className={`h-full rounded-full ${full ? 'bg-rose-500' : 'bg-sky-500'}`} style={{ width: `${share}%` }} />
      </div>
      {full && <p className="mt-2 text-xs font-medium text-rose-700">A zona está no limite: nenhuma viagem pode terminar nos seus hubs.</p>}

      <form className="mt-5 space-y-3" aria-label={`Caps of ${zone.name}`}
        onSubmit={(event) => {
          event.preventDefault()
          void run(() => changeZone(zone.code, name, caps), `Limites da zona ${name} guardados.`, 'Não foi possível guardar a zona.')
        }}>
        <label className="block text-xs font-medium text-slate-600">Name
          <input required maxLength={100} value={name} onChange={(event) => setName(event.target.value)} className={`${inputClass} mt-1`} />
        </label>
        <CapInputs caps={caps} onChange={setCaps} idPrefix={`cap-${zone.code}`} />
        <button type="submit" className={primaryButton}>Save caps</button>
      </form>

      <div className="mt-5">
        <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">Hubs</p>
        <ul className="mt-2 flex flex-wrap gap-2">
          {zone.hubCodes.length === 0 && <li className="text-xs text-slate-500">No hubs yet: the cap applies to none.</li>}
          {zone.hubCodes.map((hubCode) => (
            <li key={hubCode} className="inline-flex items-center gap-1 rounded-full bg-sky-50 py-1 pl-3 pr-1 text-xs font-semibold text-sky-800">
              {hubCode}
              <button type="button" aria-label={`Take ${hubCode} out of ${zone.name}`}
                onClick={() => void run(() => takeHubOutOfZone(zone.code, hubCode), `${hubCode} saiu da zona ${zone.name}.`, 'Não foi possível retirar o hub.')}
                className="grid h-5 w-5 place-items-center rounded-full hover:bg-sky-100">
                <X className="h-3 w-3" aria-hidden="true" />
              </button>
            </li>
          ))}
        </ul>
        <div className="mt-3 flex gap-2">
          <select aria-label={`Hub to put into ${zone.name}`} value={hubToAdd} onChange={(event) => setHubToAdd(event.target.value)} className={inputClass}>
            <option value="">Choose a hub…</option>
            {others.map((hub) => (
              <option key={hub.code} value={hub.code}>{hub.code} · {hub.name}{hub.zoneCode ? ` (now in ${hub.zoneCode})` : ''}</option>
            ))}
          </select>
          <button type="button" disabled={!hubToAdd} className={`${quietButton} shrink-0 whitespace-nowrap`}
            onClick={() => void run(() => putHubIntoZone(zone.code, hubToAdd), `${hubToAdd} entrou na zona ${zone.name}.`, 'Não foi possível mover o hub.').then(() => setHubToAdd(''))}>
            <Plus className="h-4 w-4" aria-hidden="true" /> Add hub
          </button>
        </div>
      </div>
    </article>
  )
}

function NewZoneForm({ onSaved, onError }: { onSaved: (message: string) => void, onError: (message: string) => void }) {
  const [code, setCode] = useState('')
  const [name, setName] = useState('')
  const [caps, setCaps] = useState<SeasonCaps>(s4Caps)

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    try {
      await addZone(code, name, caps)
      setCode('')
      setName('')
      setCaps(s4Caps)
      onSaved(`Zona ${name} adicionada.`)
    } catch (error) {
      onError(problemMessage(error, 'Não foi possível adicionar a zona.'))
    }
  }

  return (
    <form onSubmit={(event) => void submit(event)} aria-label="Add zone" className="space-y-3 rounded-2xl border border-dashed border-slate-300 bg-slate-50/60 p-5">
      <h3 className="text-sm font-semibold text-slate-900">New zone</h3>
      <div className="grid gap-3 sm:grid-cols-2">
        <label className="text-xs font-medium text-slate-600">Code
          <input required maxLength={32} pattern="[A-Z0-9-]+" title="Upper-case letters, digits and dashes" value={code}
            onChange={(event) => setCode(event.target.value.toUpperCase())} placeholder="MARINA" className={`${inputClass} mt-1`} />
        </label>
        <label className="text-xs font-medium text-slate-600">Name
          <input required maxLength={100} value={name} onChange={(event) => setName(event.target.value)} placeholder="Marina" className={`${inputClass} mt-1`} />
        </label>
      </div>
      <CapInputs caps={caps} onChange={setCaps} idPrefix="new-zone" />
      <button type="submit" className={primaryButton}><Plus className="h-4 w-4" aria-hidden="true" /> Add zone</button>
    </form>
  )
}

function ZoneSpeedRow({ limit, onSaved, onError }: {
  limit: ZoneSpeedLimit
  onSaved: (message: string) => void
  onError: (message: string) => void
}) {
  const [value, setValue] = useState(limit.ownLimit ? String(limit.speedLimitKmh) : '')

  const save = async () => {
    try {
      const kmh = value === '' ? null : Number(value)
      await changeZoneSpeedLimit(limit.zoneCode, kmh)
      onSaved(kmh === null
        ? `Zona ${limit.zoneName} segue o limite das outras vias.`
        : `Zona ${limit.zoneName} limitada a ${kmh} km/h.`)
    } catch (error) {
      onError(problemMessage(error, 'Não foi possível guardar o limite de velocidade.'))
    }
  }

  return (
    <tr>
      <td className="px-4 py-3 font-medium text-slate-800">{limit.zoneName} <span className="text-xs text-slate-400">{limit.zoneCode}</span></td>
      <td className="px-4 py-3 text-slate-600">{limit.speedLimitKmh} km/h{limit.ownLimit ? '' : ' (other roads)'}</td>
      <td className="px-4 py-3">
        <div className="flex items-center gap-2">
          <input type="number" min={5} max={25} value={value} placeholder="Other roads" aria-label={`Speed limit of ${limit.zoneName}`}
            onChange={(event) => setValue(event.target.value)} className={`${inputClass} w-32`} />
          <button type="button" onClick={() => void save()} className={quietButton}>Save</button>
        </div>
      </td>
    </tr>
  )
}

function TripRulesSection({ rules, onSaved, onError }: {
  rules: TripRules
  onSaved: (message: string) => void
  onError: (message: string) => void
}) {
  const [maxMinutes, setMaxMinutes] = useState(rules.maxTripDurationMinutes)
  const [roadsKmh, setRoadsKmh] = useState(rules.defaultSpeedLimitKmh)

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    try {
      await changeTripRules(maxMinutes, roadsKmh)
      onSaved(`Duração máxima de ${maxMinutes} min e ${roadsKmh} km/h nas outras vias.`)
    } catch (error) {
      onError(problemMessage(error, 'Não foi possível guardar as regras.'))
    }
  }

  return (
    <section aria-labelledby="speed-heading" className="space-y-3">
      <h2 id="speed-heading" className="flex items-center gap-2 text-lg font-semibold text-slate-900">
        <Gauge className="h-5 w-5 text-sky-700" aria-hidden="true" /> Speed limits and trip duration
      </h2>
      <p className="text-sm text-slate-500">Limits are 5 to 25 km/h; a zone without its own limit follows the one for other roads. Trips longer than the maximum (plus 5 minutes of grace) are charged overtime.</p>
      <form onSubmit={(event) => void submit(event)} aria-label="Change trip rules"
        className="grid gap-3 rounded-2xl border border-slate-200 bg-slate-50/60 p-4 sm:grid-cols-[1fr_1fr_auto] sm:items-end">
        <label className="text-xs font-medium text-slate-600">Maximum trip duration (minutes)
          <input type="number" min={30} max={480} required value={maxMinutes}
            onChange={(event) => setMaxMinutes(Number(event.target.value))} className={`${inputClass} mt-1`} />
        </label>
        <label className="text-xs font-medium text-slate-600">Speed limit on other roads (km/h)
          <input type="number" min={5} max={25} required value={roadsKmh}
            onChange={(event) => setRoadsKmh(Number(event.target.value))} className={`${inputClass} mt-1`} />
        </label>
        <button type="submit" className={primaryButton}>Save</button>
      </form>
      <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white">
        <table className="w-full text-left text-sm">
          <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
            <tr><th className="px-4 py-3">Zone</th><th className="px-4 py-3">Limit now</th><th className="px-4 py-3">Own limit (empty: other roads)</th></tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {rules.zones.map((limit) => <ZoneSpeedRow key={`${limit.zoneCode}-${limit.speedLimitKmh}-${limit.ownLimit}`} limit={limit} onSaved={onSaved} onError={onError} />)}
          </tbody>
        </table>
      </div>
    </section>
  )
}

/** US4.1: the municipality manager's backoffice for the season calendar (BR8) and the zone caps (BR3). */
export default function SeasonalRulesPage() {
  const [periods, setPeriods] = useState<SeasonPeriod[]>([])
  const [zones, setZones] = useState<Zone[]>([])
  const [hubs, setHubs] = useState<Hub[]>([])
  const [tripRules, setTripRules] = useState<TripRules | null>(null)
  const [editing, setEditing] = useState<SeasonPeriod | null>(null)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [version, setVersion] = useState(0)

  useEffect(() => {
    let active = true
    Promise.all([listSeasonPeriods(), listZones(), listHubs(), getTripRules()])
      .then(([nextPeriods, nextZones, nextHubs, nextRules]) => {
        if (!active) return
        setPeriods(nextPeriods)
        setZones(nextZones)
        setHubs(nextHubs)
        setTripRules(nextRules)
      })
      .catch((requestError: unknown) => {
        if (active) setError(problemMessage(requestError, 'Não foi possível carregar as regras sazonais.'))
      })
    return () => {
      active = false
    }
  }, [version])

  const saved = (message: string) => {
    setError('')
    setNotice(message)
    setEditing(null)
    setVersion((current) => current + 1)
  }
  const failed = (message: string) => {
    setNotice('')
    setError(message)
  }
  const remove = async (period: SeasonPeriod) => {
    try {
      await removeSeasonPeriod(period.id)
      saved(`Período "${period.name}" removido: os seus dias passam a época baixa.`)
    } catch (requestError) {
      failed(problemMessage(requestError, 'Não foi possível remover o período.'))
    }
  }

  return (
    <div className="space-y-7">
      <section className="overflow-hidden rounded-3xl bg-[#101b2b] px-6 py-7 text-white shadow-xl shadow-slate-900/10 sm:px-8">
        <p className="text-[11px] font-bold uppercase tracking-[0.2em] text-sky-300">CoastLine · Municipality</p>
        <h1 className="mt-2 text-3xl font-semibold tracking-tight">Seasonal rules</h1>
        <p className="mt-2 max-w-2xl text-sm leading-6 text-slate-300">
          The season calendar decides each day's season; prices and zone caps follow it. Periods cannot overlap, and a day outside every period is low season.
        </p>
      </section>

      {error && <div role="alert" className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800">{error}</div>}
      {notice && <div role="status" className="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">{notice}</div>}

      <section aria-labelledby="calendar-heading" className="space-y-3">
        <h2 id="calendar-heading" className="flex items-center gap-2 text-lg font-semibold text-slate-900">
          <CalendarRange className="h-5 w-5 text-sky-700" aria-hidden="true" /> Season calendar
        </h2>
        <PeriodForm key={editing?.id ?? 'new'} editing={editing} onSaved={saved} onCancel={() => setEditing(null)} onError={failed} />
        <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white">
          <table className="w-full text-left text-sm">
            <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
              <tr><th className="px-4 py-3">Season</th><th className="px-4 py-3">Name</th><th className="px-4 py-3">First day</th><th className="px-4 py-3">Last day</th><th className="px-4 py-3"><span className="sr-only">Actions</span></th></tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {periods.length === 0 && <tr><td colSpan={5} className="px-4 py-6 text-center text-slate-500">No periods: every day is low season.</td></tr>}
              {periods.map((period) => (
                <tr key={period.id}>
                  <td className="px-4 py-3"><SeasonBadge season={period.season} /></td>
                  <td className="px-4 py-3 font-medium text-slate-800">{period.name}</td>
                  <td className="px-4 py-3 text-slate-600">{period.startsOn}</td>
                  <td className="px-4 py-3 text-slate-600">{period.endsOn}</td>
                  <td className="px-4 py-3">
                    <div className="flex justify-end gap-2">
                      <button type="button" onClick={() => setEditing(period)} aria-label={`Change ${period.name}`} className={quietButton}><Pencil className="h-3.5 w-3.5" aria-hidden="true" /></button>
                      <button type="button" onClick={() => void remove(period)} aria-label={`Remove ${period.name}`} className={quietButton}><Trash2 className="h-3.5 w-3.5" aria-hidden="true" /></button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      <section aria-labelledby="zones-heading" className="space-y-3">
        <h2 id="zones-heading" className="flex items-center gap-2 text-lg font-semibold text-slate-900">
          <MapPinned className="h-5 w-5 text-sky-700" aria-hidden="true" /> Zone caps
        </h2>
        <p className="text-sm text-slate-500">A trip cannot end at a hub of a zone that already holds its cap for today's season. Lowering a cap moves no vehicle.</p>
        <div className="grid gap-4 xl:grid-cols-2">
          {zones.map((zone) => (
            <ZoneCard key={`${zone.code}-${version}`} zone={zone} hubs={hubs} onChanged={saved} onError={failed} />
          ))}
          <NewZoneForm onSaved={saved} onError={failed} />
        </div>
      </section>

      {tripRules && <TripRulesSection key={version} rules={tripRules} onSaved={saved} onError={failed} />}
    </div>
  )
}
