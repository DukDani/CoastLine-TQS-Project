import { useEffect, useMemo, useState, type ReactNode } from 'react'
import { isAxiosError } from 'axios'
import { Bike, CalendarClock, Clock3, MapPin, Zap } from 'lucide-react'
import { Link } from 'react-router-dom'
import { bookVehicle, finishTrip, getAvailableVehicles, getMyBookings, getMyTrips, startTrip, unlockBooking, type Booking, type Trip } from '../api/rides'
import type { ReservableVehicle, VehicleType } from '../api/vehicles'
import { useAuth } from '../auth/useAuth'

const vehicleTypes: VehicleType[] = ['E_BIKE', 'E_SCOOTER', 'CARGO_BIKE', 'ADAPTED_BIKE']
const inputClass = 'w-full rounded-xl border border-slate-200 bg-white px-3.5 py-3 text-sm text-slate-800 outline-none transition focus:border-sky-500 focus:ring-4 focus:ring-sky-100'
const buttonClass = 'inline-flex items-center justify-center gap-2 rounded-xl bg-slate-900 px-4 py-3 text-sm font-semibold text-white transition hover:bg-slate-700 disabled:cursor-not-allowed disabled:bg-slate-300'

function localDateTime(value: Date): string {
  const offset = value.getTimezoneOffset() * 60_000
  return new Date(value.getTime() - offset).toISOString().slice(0, 16)
}

function problemMessage(error: unknown): string {
  if (isAxiosError(error)) {
    const status = error.response?.status
    if (status === 401) return 'A sessão expirou. Inicia sessão novamente.'
    if (status === 403) return 'Esta ação está disponível apenas para contas de turista.'
    if (status === 404) return 'Este veículo já não está disponível. Atualiza a lista.'
    if (status === 409) return 'O veículo deixou de estar disponível para este horário. Escolhe outro veículo ou período.'
    const detail = (error.response?.data as { detail?: string } | undefined)?.detail
    if (detail) return detail
  }
  return 'Não foi possível concluir o pedido. Tenta novamente.'
}

/**
 * An unlock without a valid pass or single trip (BR6) points the tourist to the passes page. A card that refuses the
 * EUR 20 deposit of a pass's first unlock (BR7) is also a 402, told apart by the server's detail.
 */
function unlockMessage(error: unknown): ReactNode {
  if (isAxiosError(error) && error.response?.status === 502) {
    return 'O serviço de pagamentos não está disponível. Não foi cobrado nada e o veículo não foi desbloqueado; tenta mais tarde.'
  }
  if (isAxiosError(error) && error.response?.status === 402) {
    const detail = (error.response.data as { detail?: string } | undefined)?.detail ?? ''
    if (detail.includes('deposit')) {
      return 'O cartão do teu passe recusou a caução de 20 €, por isso o veículo não foi desbloqueado. Compra um passe com outro cartão.'
    }
    return <>Precisas de um passe ou de uma viagem simples para desbloquear um veículo. <Link to="/passes" className="font-semibold underline">Comprar um passe</Link></>
  }
  return problemMessage(error)
}

interface EndTripProblem {
  detail?: string
  suggestedHub?: { code: string, name: string, distanceMeters: number }
  fullZone?: string
}

/** A refused trip end (BR3, BR4) explains why and, when the hub or its zone is full, names the nearest hub with space. */
function endTripMessage(error: unknown): string {
  if (isAxiosError(error) && error.response?.status === 409) {
    const problem = error.response.data as EndTripProblem | undefined
    if (problem?.suggestedHub) {
      const { name, distanceMeters } = problem.suggestedHub
      const reason = problem.fullZone
        ? `A zona ${problem.fullZone} atingiu o limite de veículos desta época.`
        : 'O hub está cheio.'
      return `${reason} Hub mais próximo com espaço: ${name} (${distanceMeters} m).`
    }
    if (problem?.detail) return problem.detail
  }
  return problemMessage(error)
}

function vehicleLabel(type: VehicleType): string {
  return type.replaceAll('_', ' ').toLowerCase().replace(/^\w/, (letter) => letter.toUpperCase())
}

export default function RidesPage() {
  const { account } = useAuth()
  const [vehicles, setVehicles] = useState<ReservableVehicle[]>([])
  const [hubs, setHubs] = useState<{ code: string; name: string }[]>([])
  const [selectedHub, setSelectedHub] = useState('')
  const [selectedType, setSelectedType] = useState<VehicleType | ''>('')
  const [selectedVehicle, setSelectedVehicle] = useState<ReservableVehicle | null>(null)
  const [startsAt, setStartsAt] = useState(() => localDateTime(new Date(Date.now() + 10 * 60_000)))
  const [endsAt, setEndsAt] = useState(() => localDateTime(new Date(Date.now() + 70 * 60_000)))
  const [bookings, setBookings] = useState<Booking[]>([])
  const [trips, setTrips] = useState<Trip[]>([])
  const [now, setNow] = useState(() => Date.now())
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<ReactNode>(null)
  const [notice, setNotice] = useState<string | null>(null)

  useEffect(() => {
    const timer = window.setInterval(() => setNow(Date.now()), 15_000)
    return () => window.clearInterval(timer)
  }, [])

  useEffect(() => {
    let active = true
    Promise.all([
      getAvailableVehicles(selectedHub || undefined, selectedType || undefined),
      getAvailableVehicles(),
      getMyBookings(),
      getMyTrips(),
    ]).then(([available, publicVehicles, myBookings, myTrips]) => {
      if (!active) return
      setVehicles(available)
      setHubs([...new Set(publicVehicles.map((vehicle) => vehicle.hubCode).filter((hub): hub is string => Boolean(hub)))]
        .map((code) => ({ code, name: code })))
      setBookings(myBookings)
      setTrips(myTrips)
      setError(null)
    }).catch((reason: unknown) => {
      if (active) setError(problemMessage(reason))
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [selectedHub, selectedType])

  const minimumStart = useMemo(() => localDateTime(new Date(now + 60_000)), [now])
  const activeTrip = trips.find((item) => item.endedAt === null)

  async function reserve() {
    if (!selectedVehicle) return
    setBusy(true)
    setError(null)
    setNotice(null)
    try {
      const booking = await bookVehicle(selectedVehicle.code, new Date(startsAt).toISOString(), new Date(endsAt).toISOString())
      setBookings((current) => [booking, ...current])
      setSelectedVehicle(null)
      setNotice(`Reserva ${booking.id} criada para ${booking.vehicleCode}. Poderás desbloqueá-la a partir da hora de início.`)
      void getAvailableVehicles(selectedHub || undefined, selectedType || undefined).then(setVehicles).catch(() => undefined)
    } catch (reason) {
      setError(problemMessage(reason))
    } finally {
      setBusy(false)
    }
  }

  async function rideNow(vehicle: ReservableVehicle) {
    setBusy(true)
    setError(null)
    setNotice(null)
    try {
      const started = await startTrip(vehicle.code)
      setTrips((current) => [started, ...current])
      void getAvailableVehicles(selectedHub || undefined, selectedType || undefined).then(setVehicles).catch(() => undefined)
    } catch (reason) {
      setError(unlockMessage(reason))
    } finally {
      setBusy(false)
    }
  }

  async function unlock(booking: Booking) {
    setBusy(true)
    setError(null)
    try {
      const started = await unlockBooking(booking.id)
      setTrips((current) => [started, ...current])
      setBookings((current) => current.map((item) => item.id === booking.id ? { ...item, status: 'UNLOCKED' } : item))
      setNotice(`Viagem iniciada com ${started.vehicleCode}.`)
    } catch (reason) {
      setError(unlockMessage(reason))
    } finally {
      setBusy(false)
    }
  }

  async function endTrip(tripToEnd: Trip) {
    setBusy(true)
    setError(null)
    setNotice(null)
    try {
      const ended = await finishTrip(tripToEnd.id)
      setTrips((current) => current.map((item) => item.id === ended.id ? ended : item))
      setNotice(`Viagem com ${ended.vehicleCode} terminada. O veículo foi trancado.`)
      void getAvailableVehicles(selectedHub || undefined, selectedType || undefined).then(setVehicles).catch(() => undefined)
    } catch (reason) {
      setError(endTripMessage(reason))
    } finally {
      setBusy(false)
    }
  }

  if (account?.role !== 'TOURIST') {
    return <section className="mx-auto max-w-3xl rounded-3xl border border-slate-200 bg-white p-8 text-center shadow-sm">
      <Bike className="mx-auto h-8 w-8 text-sky-600" />
      <h1 className="mt-4 text-xl font-semibold">Ride booking</h1>
      <p className="mt-2 text-sm text-slate-500">Inicia sessão com uma conta de turista para reservar ou desbloquear um veículo.</p>
    </section>
  }

  return (
    <div className="space-y-7">
      <header className="relative overflow-hidden rounded-3xl bg-[#102033] px-6 py-7 text-white shadow-xl shadow-slate-900/10 sm:px-9 sm:py-9">
        <div className="pointer-events-none absolute -right-10 -top-20 h-64 w-64 rounded-full bg-sky-400/15 blur-3xl" />
        <div className="relative max-w-3xl">
          <p className="text-[11px] font-bold uppercase tracking-[0.2em] text-sky-300">CoastLine · Rides</p>
          <h1 className="mt-3 text-3xl font-semibold tracking-tight sm:text-4xl">Your next ride starts here.</h1>
          <p className="mt-3 max-w-xl text-sm leading-6 text-slate-300">Choose an available vehicle for an immediate trip or reserve it for a later time.</p>
        </div>
      </header>

      {error && <p role="alert" className="rounded-2xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800">{error}</p>}
      {notice && <p role="status" className="rounded-2xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">{notice}</p>}

      {activeTrip && <section key={activeTrip.id} className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-sky-200 bg-sky-50 p-5">
        <div><p className="text-sm font-semibold text-sky-950">Trip in progress · {activeTrip.vehicleCode}</p><p className="mt-1 text-xs text-sky-800">Started {new Date(activeTrip.startedAt).toLocaleString()}</p></div>
        <button className={buttonClass} type="button" disabled={busy} onClick={() => endTrip(activeTrip)}>End trip and lock vehicle</button>
      </section>}

      <section className="grid gap-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm sm:grid-cols-[1fr_1fr_auto] sm:items-end sm:p-5">
        <label className="block space-y-2 text-xs font-semibold text-slate-600">Hub
          <select className={inputClass} value={selectedHub} onChange={(event) => { setLoading(true); setSelectedHub(event.target.value) }}>
            <option value="">All hubs</option>
            {hubs.map((hub) => <option key={hub.code} value={hub.code}>{hub.name} · {hub.code}</option>)}
          </select>
        </label>
        <label className="block space-y-2 text-xs font-semibold text-slate-600">Vehicle type
          <select className={inputClass} value={selectedType} onChange={(event) => { setLoading(true); setSelectedType(event.target.value as VehicleType | '') }}>
            <option value="">All types</option>
            {vehicleTypes.map((type) => <option key={type} value={type}>{vehicleLabel(type)}</option>)}
          </select>
        </label>
        <p className="flex items-center gap-2 pb-1 text-xs text-slate-500"><MapPin className="h-4 w-4" />{vehicles.length} available</p>
      </section>

      {selectedVehicle && <section className="grid gap-4 rounded-2xl border border-sky-200 bg-white p-5 shadow-sm sm:grid-cols-[1fr_1fr_auto] sm:items-end">
        <div className="sm:col-span-3"><h2 className="font-semibold text-slate-900">Reserve {selectedVehicle.code}</h2><p className="mt-1 text-xs text-slate-500">Bookings unlock from their start time and expire 15 minutes later if unused.</p></div>
        <label className="block space-y-2 text-xs font-semibold text-slate-600">Starts at
          <input className={inputClass} type="datetime-local" min={minimumStart} value={startsAt} onChange={(event) => setStartsAt(event.target.value)} />
        </label>
        <label className="block space-y-2 text-xs font-semibold text-slate-600">Ends at
          <input className={inputClass} type="datetime-local" min={startsAt} value={endsAt} onChange={(event) => setEndsAt(event.target.value)} />
        </label>
        <div className="flex gap-2"><button className={buttonClass} type="button" disabled={busy || !startsAt || !endsAt || new Date(endsAt) <= new Date(startsAt)} onClick={reserve}><CalendarClock className="h-4 w-4" />{busy ? 'Working…' : 'Confirm booking'}</button><button type="button" className="rounded-xl border border-slate-200 px-4 py-3 text-sm font-semibold text-slate-600 hover:bg-slate-50" onClick={() => setSelectedVehicle(null)}>Cancel</button></div>
      </section>}

      {bookings.length > 0 && <section className="space-y-3">
        <div><h2 className="text-lg font-semibold text-slate-900">Your reservations</h2><p className="mt-1 text-sm text-slate-600">Your reservation history.</p></div>
        {bookings.map((booking) => {
          const begins = new Date(booking.startsAt).getTime()
          const canUnlock = booking.status === 'BOOKED' && now >= begins && now < begins + 15 * 60_000
          return <article key={booking.id} className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
            <div><p className="font-semibold text-slate-900">{booking.vehicleCode} <span className="ml-2 rounded-full bg-sky-50 px-2 py-1 text-[10px] font-bold uppercase tracking-wide text-sky-800">{booking.status}</span></p><p className="mt-1 text-xs text-slate-500">{new Date(booking.startsAt).toLocaleString()} – {new Date(booking.endsAt).toLocaleTimeString()}</p></div>
            {booking.status === 'BOOKED' && <button className={buttonClass} disabled={busy || !canUnlock || Boolean(activeTrip)} onClick={() => unlock(booking)}><Zap className="h-4 w-4" />{activeTrip ? 'End your current trip first' : canUnlock ? 'Unlock and start' : now < begins ? 'Available at start time' : 'Booking expired'}</button>}
          </article>
        })}
      </section>}

      {trips.length > 0 && <section className="space-y-3">
        <div><h2 className="text-lg font-semibold text-slate-900">Trip history</h2><p className="mt-1 text-sm text-slate-600">Trips associated with your account.</p></div>
        <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm"><div className="divide-y divide-slate-100">{trips.filter((item) => item.endedAt !== null).map((item) => <article key={item.id} className="flex flex-wrap items-center justify-between gap-3 px-5 py-4"><div><p className="font-mono text-sm font-semibold text-slate-900">{item.vehicleCode}</p><p className="mt-1 text-xs text-slate-500">{new Date(item.startedAt).toLocaleString()} – {item.endedAt ? new Date(item.endedAt).toLocaleString() : ''}</p></div><span className="rounded-full bg-slate-100 px-2.5 py-1 text-[10px] font-bold uppercase tracking-wide text-slate-600">Completed</span></article>)}</div></div>
      </section>}

      <section className="space-y-3">
        <div className="flex items-end justify-between gap-3"><div><h2 className="text-lg font-semibold text-slate-900">Available now</h2><p className="mt-1 text-sm text-slate-600">Vehicles ready for a trip or reservation.</p></div><span className="hidden items-center gap-1.5 text-xs text-slate-600 sm:flex"><Clock3 className="h-3.5 w-3.5" />Current availability</span></div>
        {loading ? <div className="rounded-2xl border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">Finding available vehicles…</div> : vehicles.length === 0 ? <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-10 text-center"><Bike className="mx-auto h-8 w-8 text-slate-300" /><p className="mt-3 font-semibold text-slate-700">No vehicles match these filters</p><p className="mt-1 text-sm text-slate-500">Try another hub or vehicle type.</p></div> : <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-3">
          {vehicles.map((vehicle) => <article key={vehicle.code} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm transition hover:-translate-y-0.5 hover:shadow-md">
            <div className="flex items-start justify-between"><div className="grid h-11 w-11 place-items-center rounded-xl bg-sky-50 text-sky-700"><Bike className="h-5 w-5" /></div><span className="rounded-full bg-emerald-50 px-2.5 py-1 text-[10px] font-bold uppercase tracking-wide text-emerald-700">Available</span></div>
            <h3 className="mt-4 font-mono text-lg font-semibold text-slate-900">{vehicle.code}</h3><p className="mt-1 text-sm text-slate-500">{vehicleLabel(vehicle.type)}</p>
            <div className="mt-4 flex items-center border-t border-slate-100 pt-4 text-xs text-slate-500"><span className="inline-flex items-center gap-1.5"><MapPin className="h-3.5 w-3.5" />{vehicle.hubCode ?? 'No hub'}</span></div>
            <div className="mt-4 grid grid-cols-2 gap-2"><button className={buttonClass} disabled={busy || Boolean(activeTrip)} onClick={() => rideNow(vehicle)}><Zap className="h-4 w-4" />{activeTrip ? 'Trip in progress' : 'Ride now'}</button><button className="rounded-xl border border-sky-200 bg-sky-50 px-3 py-3 text-xs font-semibold text-sky-800 transition hover:bg-sky-100 disabled:opacity-50" disabled={busy || Boolean(activeTrip)} onClick={() => { setSelectedVehicle(vehicle); setNotice(null) }}>Book later</button></div>
          </article>)}
        </div>}
      </section>
    </div>
  )
}
