import { useEffect, useState } from 'react'
import { isAxiosError } from 'axios'
import { Clock3, Receipt, Ticket, Zap } from 'lucide-react'
import { Link } from 'react-router-dom'
import { getMyDashboard, type ChargeStatus, type ChargeType, type DashboardTrip, type TouristDashboard } from '../api/dashboard'
import type { PassProduct } from '../api/passes'

const euros = new Intl.NumberFormat('pt-PT', { style: 'currency', currency: 'EUR' })
const dateTime = new Intl.DateTimeFormat('pt-PT', { dateStyle: 'short', timeStyle: 'short' })

const productName: Record<PassProduct, string> = {
  SINGLE_TRIP: 'Single trip',
  DAY: 'Day pass',
  THREE_DAY: '3-day pass',
  SEVEN_DAY: '7-day pass',
}

const chargeName: Record<ChargeType, string> = {
  PASS: 'Pass',
  DEPOSIT_HOLD: 'Deposit hold',
  OVERTIME: 'Overtime',
}

const chargeStatusStyle: Record<ChargeStatus, string> = {
  CHARGED: 'bg-slate-100 text-slate-700',
  UNPAID: 'bg-red-50 text-red-700',
  HELD: 'bg-amber-50 text-amber-800',
  RELEASED: 'bg-emerald-50 text-emerald-700',
  CAPTURED: 'bg-orange-50 text-orange-800',
}

const chargeStatusName: Record<ChargeStatus, string> = {
  CHARGED: 'Charged',
  UNPAID: 'Unpaid',
  HELD: 'Held',
  RELEASED: 'Released',
  CAPTURED: 'Partly kept',
}

const cardClass = 'rounded-2xl border border-slate-200 bg-white p-5 shadow-sm'

function problemMessage(error: unknown): string {
  if (isAxiosError(error)) {
    const status = error.response?.status
    if (status === 401) return 'Your session expired. Log in again.'
    if (status === 403) return 'The dashboard is only for tourist accounts.'
  }
  return 'Could not load your dashboard. Try again.'
}

function tripCost(trip: DashboardTrip): string {
  return trip.costCents > 0 ? `${euros.format(trip.costCents / 100)} overtime (${trip.overtimeMinutes} min)` : 'No extra cost'
}

/** US3.4: active and past trips, the current pass and every charge, so the tourist can track what they spend. */
export default function DashboardPage() {
  const [dashboard, setDashboard] = useState<TouristDashboard | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let active = true
    getMyDashboard()
      .then((data) => { if (active) setDashboard(data) })
      .catch((reason: unknown) => { if (active) setError(problemMessage(reason)) })
    return () => { active = false }
  }, [])

  if (error) return <p role="alert" className="rounded-xl bg-rose-50 p-4 text-sm text-rose-700">{error}</p>
  if (!dashboard) return <p className="text-sm text-slate-600">Loading your dashboard…</p>

  const { activeTrip, pastTrips, currentPass, charges, totalChargedCents } = dashboard

  return (
    <section className="space-y-6">
      <header>
        <h1 className="text-2xl font-semibold text-slate-900">My dashboard</h1>
        <p className="mt-1 text-sm text-slate-600">Your trips, passes and what you have been charged.</p>
      </header>

      <div className="grid gap-4 md:grid-cols-3">
        <article className={cardClass} aria-label="Active trip">
          <h2 className="flex items-center gap-2 text-sm font-semibold text-slate-700"><Zap className="h-4 w-4" aria-hidden="true" />Active trip</h2>
          {activeTrip ? (
            <div className="mt-3 text-sm text-slate-700">
              <p className="text-lg font-semibold text-slate-900">{activeTrip.vehicleCode}</p>
              <p>Started {dateTime.format(new Date(activeTrip.startedAt))} · {activeTrip.durationMinutes} min so far</p>
              <p className="mt-1">{tripCost(activeTrip)}</p>
              <Link to="/rides" className="mt-3 inline-block text-sm font-semibold text-sky-700 hover:underline">End it on the rides page</Link>
            </div>
          ) : <p className="mt-3 text-sm text-slate-500">No trip in progress.</p>}
        </article>

        <article className={cardClass} aria-label="Current pass">
          <h2 className="flex items-center gap-2 text-sm font-semibold text-slate-700"><Ticket className="h-4 w-4" aria-hidden="true" />Current pass</h2>
          {currentPass ? (
            <div className="mt-3 text-sm text-slate-700">
              <p className="text-lg font-semibold text-slate-900">{productName[currentPass.product]}</p>
              <p>{currentPass.validUntil
                ? `Valid until ${dateTime.format(new Date(currentPass.validUntil))}`
                : 'Starts at your next unlock'}</p>
            </div>
          ) : (
            <p className="mt-3 text-sm text-slate-500">No pass to ride with. <Link to="/passes" className="font-semibold text-sky-700 hover:underline">Buy one</Link></p>
          )}
        </article>

        <article className={cardClass} aria-label="Total charged">
          <h2 className="flex items-center gap-2 text-sm font-semibold text-slate-700"><Receipt className="h-4 w-4" aria-hidden="true" />Total charged</h2>
          <p className="mt-3 text-2xl font-semibold text-slate-900">{euros.format(totalChargedCents / 100)}</p>
          <p className="text-xs text-slate-500">Passes and paid overtime. Deposit holds are not included; unpaid overtime is taken from the deposit when the pass ends.</p>
        </article>
      </div>

      <article className={cardClass}>
        <h2 className="flex items-center gap-2 text-sm font-semibold text-slate-700"><Clock3 className="h-4 w-4" aria-hidden="true" />Past trips</h2>
        {pastTrips.length === 0 ? <p className="mt-3 text-sm text-slate-500">No trips yet.</p> : (
          <table className="mt-3 w-full text-left text-sm">
            <thead className="text-xs uppercase text-slate-500">
              <tr><th className="py-2">Vehicle</th><th>Started</th><th>Duration</th><th>Cost</th></tr>
            </thead>
            <tbody>
              {pastTrips.map((trip) => (
                <tr key={trip.id} className="border-t border-slate-100">
                  <td className="py-2 font-medium text-slate-900">{trip.vehicleCode}</td>
                  <td>{dateTime.format(new Date(trip.startedAt))}</td>
                  <td>{trip.durationMinutes} min</td>
                  <td>{tripCost(trip)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </article>

      <article className={cardClass}>
        <h2 className="flex items-center gap-2 text-sm font-semibold text-slate-700"><Receipt className="h-4 w-4" aria-hidden="true" />Charges</h2>
        {charges.length === 0 ? <p className="mt-3 text-sm text-slate-500">Nothing charged yet.</p> : (
          <table className="mt-3 w-full text-left text-sm">
            <thead className="text-xs uppercase text-slate-500">
              <tr><th className="py-2">Date</th><th>Type</th><th>Description</th><th>Amount</th><th>Status</th></tr>
            </thead>
            <tbody>
              {charges.map((charge, index) => (
                <tr key={`${charge.type}-${charge.at}-${index}`} className="border-t border-slate-100">
                  <td className="py-2">{dateTime.format(new Date(charge.at))}</td>
                  <td>{chargeName[charge.type]}</td>
                  <td>{charge.description}</td>
                  <td>{euros.format(charge.amountCents / 100)}</td>
                  <td><span className={`rounded-full px-2 py-0.5 text-xs font-semibold ${chargeStatusStyle[charge.status]}`}>{chargeStatusName[charge.status]}</span></td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </article>
    </section>
  )
}
