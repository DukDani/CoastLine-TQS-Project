import { useEffect, useState } from 'react'
import { isAxiosError } from 'axios'
import { CalendarDays, CreditCard, Sun, Ticket } from 'lucide-react'
import { Link } from 'react-router-dom'
import { buyPass, getMyPasses, getPassOffers, type Pass, type PassOffers, type PassProduct, type PassStatus, type Season } from '../api/passes'
import { useAuth } from '../auth/useAuth'

const euros = new Intl.NumberFormat('pt-PT', { style: 'currency', currency: 'EUR' })

const productName: Record<PassProduct, string> = {
  SINGLE_TRIP: 'Single trip',
  DAY: 'Day pass',
  THREE_DAY: '3-day pass',
  SEVEN_DAY: '7-day pass',
}

const productDescription: Record<PassProduct, string> = {
  SINGLE_TRIP: 'One unlock, for one trip.',
  DAY: 'Unlimited trips from your first unlock until 23:59 that day.',
  THREE_DAY: 'Unlimited trips from your first unlock until 23:59 on the third day.',
  SEVEN_DAY: 'Unlimited trips from your first unlock until 23:59 on the seventh day.',
}

const seasonName: Record<Season, string> = {
  LOW: 'Low season',
  MID: 'Mid season',
  HIGH: 'High season',
  EVENT: 'Event days',
}

const statusStyle: Record<PassStatus, string> = {
  NOT_STARTED: 'bg-sky-50 text-sky-800',
  ACTIVE: 'bg-emerald-50 text-emerald-700',
  USED: 'bg-slate-100 text-slate-600',
  EXPIRED: 'bg-slate-100 text-slate-600',
}

const statusName: Record<PassStatus, string> = {
  NOT_STARTED: 'Not started',
  ACTIVE: 'Active',
  USED: 'Used',
  EXPIRED: 'Expired',
}

/**
 * Stripe's test-mode card tokens. Only test payments exist (sandbox or Stripe test mode), so the tourist picks a
 * test card instead of typing a card number; no real card is ever charged.
 */
const testCards = [
  { token: 'pm_card_visa', label: 'Test Visa (approved)' },
  { token: 'pm_card_chargeDeclined', label: 'Test card that is declined' },
]

const buttonClass = 'inline-flex w-full items-center justify-center gap-2 rounded-xl bg-slate-900 px-4 py-3 text-sm font-semibold text-white transition hover:bg-slate-700 disabled:cursor-not-allowed disabled:bg-slate-300'

function problemMessage(error: unknown): string {
  if (isAxiosError(error)) {
    const status = error.response?.status
    if (status === 401) return 'Your session expired. Log in again.'
    if (status === 403) return 'Only tourist accounts can buy passes.'
    const detail = (error.response?.data as { detail?: string } | undefined)?.detail
    if ((status === 402 || status === 502) && detail) return detail
  }
  return 'The request could not be completed. Try again.'
}

function validity(pass: Pass): string {
  if (pass.status === 'NOT_STARTED') {
    return pass.product === 'SINGLE_TRIP' ? 'Ready for one trip.' : 'Its validity starts at your first unlock.'
  }
  if (pass.status === 'USED') return 'Used for one trip.'
  if (pass.validUntil) {
    const until = new Date(pass.validUntil).toLocaleString()
    return pass.status === 'ACTIVE' ? `Valid until ${until}.` : `Ended ${until}.`
  }
  return ''
}

/** US2.1: compare today's passes at the season's price (BR8) and buy one; BR6 decides how long it lasts. */
export default function PassesPage() {
  const { account } = useAuth()
  const isTourist = account?.role === 'TOURIST'
  const [offers, setOffers] = useState<PassOffers | null>(null)
  const [passes, setPasses] = useState<Pass[]>([])
  const [card, setCard] = useState(testCards[0].token)
  const [buying, setBuying] = useState<PassProduct | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)

  useEffect(() => {
    let active = true
    getPassOffers()
      .then((today) => { if (active) setOffers(today) })
      .catch((reason: unknown) => { if (active) setError(problemMessage(reason)) })
    return () => { active = false }
  }, [])

  useEffect(() => {
    if (!isTourist) return
    let active = true
    getMyPasses()
      .then((mine) => { if (active) setPasses(mine) })
      .catch((reason: unknown) => { if (active) setError(problemMessage(reason)) })
    return () => { active = false }
  }, [isTourist])

  async function buy(product: PassProduct) {
    setBuying(product)
    setError(null)
    setNotice(null)
    try {
      const bought = await buyPass(product, card)
      setPasses((current) => [bought, ...current])
      setNotice(`${productName[bought.product]} bought for ${euros.format(bought.priceCents / 100)}. ${validity(bought)}`)
    } catch (reason) {
      setError(problemMessage(reason))
    } finally {
      setBuying(null)
    }
  }

  return (
    <div className="space-y-7">
      <header className="relative overflow-hidden rounded-3xl bg-[#102033] px-6 py-7 text-white shadow-xl shadow-slate-900/10 sm:px-9 sm:py-9">
        <div className="pointer-events-none absolute -right-10 -top-20 h-64 w-64 rounded-full bg-sky-400/15 blur-3xl" />
        <div className="relative max-w-3xl">
          <p className="text-[11px] font-bold uppercase tracking-[0.2em] text-sky-300">CoastLine · Passes</p>
          <h1 className="mt-3 text-3xl font-semibold tracking-tight sm:text-4xl">Passes and prices</h1>
          <p className="mt-3 max-w-xl text-sm leading-6 text-slate-300">
            Compare today's prices and buy a single trip or a pass. You need one to unlock a vehicle.
          </p>
          {offers && (
            <p className="mt-5 inline-flex items-center gap-2 rounded-full bg-white/10 px-3 py-1.5 text-xs font-semibold text-sky-100">
              <Sun className="h-4 w-4" aria-hidden="true" />
              {seasonName[offers.season]} prices · {new Date(`${offers.date}T00:00:00`).toLocaleDateString()}
            </p>
          )}
        </div>
      </header>

      {error && <p role="alert" className="rounded-2xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800">{error}</p>}
      {notice && (
        <p role="status" className="rounded-2xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">
          {notice} <Link to="/rides" className="font-semibold underline">Find a ride</Link>
        </p>
      )}

      {isTourist ? (
        <section className="flex flex-wrap items-end gap-4 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm sm:p-5">
          <label className="block min-w-64 space-y-2 text-xs font-semibold text-slate-600">Pay with
            <select className="w-full rounded-xl border border-slate-200 bg-white px-3.5 py-3 text-sm text-slate-800 outline-none focus:border-sky-500 focus:ring-4 focus:ring-sky-100"
              value={card} onChange={(event) => setCard(event.target.value)}>
              {testCards.map((option) => <option key={option.token} value={option.token}>{option.label}</option>)}
            </select>
          </label>
          <p className="flex items-center gap-2 pb-3 text-xs text-slate-500">
            <CreditCard className="h-4 w-4" aria-hidden="true" />
            Test mode: no real card is charged.
          </p>
        </section>
      ) : (
        <p className="rounded-2xl border border-sky-200 bg-sky-50 px-4 py-3 text-sm text-sky-900">
          {account
            ? 'Only tourist accounts can buy passes.'
            : <><Link to="/login" className="font-semibold underline">Log in</Link> or <Link to="/signup" className="font-semibold underline">sign up</Link> as a tourist to buy a pass.</>}
        </p>
      )}

      <section aria-label="Today's offers" className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
        {offers === null && !error && <p className="text-sm text-slate-500">Loading today's prices…</p>}
        {offers?.offers.map((offer) => (
          <article key={offer.product} data-testid={`offer-${offer.product}`} className="flex flex-col rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
            <div className="grid h-11 w-11 place-items-center rounded-xl bg-sky-50 text-sky-700">
              {offer.product === 'SINGLE_TRIP' ? <Ticket className="h-5 w-5" aria-hidden="true" /> : <CalendarDays className="h-5 w-5" aria-hidden="true" />}
            </div>
            <h2 className="mt-4 font-semibold text-slate-900">{productName[offer.product]}</h2>
            <p className="mt-1 text-3xl font-semibold tracking-tight text-slate-900">{euros.format(offer.priceCents / 100)}</p>
            <p className="mt-2 flex-1 text-sm text-slate-500">{productDescription[offer.product]}</p>
            {isTourist && (
              <button type="button" className={`${buttonClass} mt-5`} disabled={buying !== null} onClick={() => buy(offer.product)}>
                {buying === offer.product ? 'Paying…' : `Buy ${productName[offer.product].toLowerCase()}`}
              </button>
            )}
          </article>
        ))}
      </section>

      {isTourist && (
        <section aria-labelledby="your-passes" className="space-y-3">
          <div>
            <h2 id="your-passes" className="text-lg font-semibold text-slate-900">Your passes</h2>
            <p className="mt-1 text-sm text-slate-500">Each unlock uses your active pass first, then the oldest one not started yet.</p>
          </div>
          {passes.length === 0 ? (
            <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-8 text-center text-sm text-slate-500">You have no passes yet.</div>
          ) : (
            <div className="divide-y divide-slate-100 overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">
              {passes.map((pass) => (
                <article key={pass.id} className="flex flex-wrap items-center justify-between gap-3 px-5 py-4">
                  <div>
                    <p className="font-semibold text-slate-900">
                      {productName[pass.product]}
                      <span className="ml-2 text-sm font-normal text-slate-500">{euros.format(pass.priceCents / 100)} · {seasonName[pass.season]}</span>
                    </p>
                    <p className="mt-1 text-xs text-slate-500">{validity(pass)}</p>
                  </div>
                  <span className={`rounded-full px-2.5 py-1 text-[10px] font-bold uppercase tracking-wide ${statusStyle[pass.status]}`}>{statusName[pass.status]}</span>
                </article>
              ))}
            </div>
          )}
        </section>
      )}
    </div>
  )
}
