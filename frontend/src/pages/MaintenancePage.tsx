import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { isAxiosError } from 'axios'
import { ClipboardList, RefreshCw, Wrench } from 'lucide-react'
import { getMaintenanceTechnicians, getMaintenanceTickets, openMaintenanceTicket, type MaintenanceTechnician, type MaintenanceTicket } from '../api/maintenance'
import { getVehicles, type Vehicle } from '../api/vehicles'
import { canOperateFleet } from '../auth/roles'
import { useAuth } from '../auth/useAuth'

const inputClass = 'w-full rounded-xl border border-slate-200 bg-white px-3.5 py-3 text-sm text-slate-800 outline-none transition focus:border-sky-500 focus:ring-4 focus:ring-sky-100'
const labelClass = 'block space-y-2 text-xs font-semibold text-slate-600'
const buttonClass = 'inline-flex items-center justify-center gap-2 rounded-xl bg-slate-900 px-4 py-3 text-sm font-semibold text-white transition hover:bg-slate-700 disabled:cursor-not-allowed disabled:bg-slate-300'

function message(error: unknown): string {
  if (isAxiosError(error)) {
    const status = error.response?.status
    if (status === 401) return 'A sessão expirou. Inicia sessão novamente.'
    if (status === 403) return 'Só operadores e administradores podem gerir tickets.'
    if (status === 404) return 'O veículo ou o técnico selecionado já não existe.'
    if (status === 409) return 'O veículo não está num estado que permita abrir um ticket.'
    const detail = (error.response?.data as { detail?: string } | undefined)?.detail
    if (detail) return detail
  }
  return 'Não foi possível carregar ou guardar os tickets. Tenta novamente.'
}

function formatDate(value: string): string {
  return new Intl.DateTimeFormat('pt-PT', { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(value))
}

export default function MaintenancePage() {
  const { account } = useAuth()
  const [vehicles, setVehicles] = useState<Vehicle[]>([])
  const [technicians, setTechnicians] = useState<MaintenanceTechnician[]>([])
  const [tickets, setTickets] = useState<MaintenanceTicket[]>([])
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)

  const refresh = useCallback(async () => {
    try {
      const [fleet, staff, openTickets] = await Promise.all([
        getVehicles(),
        getMaintenanceTechnicians(),
        getMaintenanceTickets(),
      ])
      setVehicles(fleet)
      setTechnicians(staff)
      setTickets(openTickets)
      setError(null)
    } catch (reason) {
      setError(message(reason))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    let active = true
    Promise.all([getVehicles(), getMaintenanceTechnicians(), getMaintenanceTickets()])
      .then(([fleet, staff, openTickets]) => {
        if (!active) return
        setVehicles(fleet)
        setTechnicians(staff)
        setTickets(openTickets)
      })
      .catch((reason: unknown) => { if (active) setError(message(reason)) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [])

  if (!canOperateFleet(account)) {
    return <section className="mx-auto max-w-3xl rounded-3xl border border-slate-200 bg-white p-8 text-center shadow-sm">
      <Wrench className="mx-auto h-8 w-8 text-sky-600" />
      <h1 className="mt-4 text-xl font-semibold">Tickets de manutenção</h1>
      <p className="mt-2 text-sm text-slate-500">Esta área está disponível para operadores e administradores.</p>
    </section>
  }

  async function submitTicket(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    setBusy(true)
    setError(null)
    setNotice(null)
    try {
      const ticket = await openMaintenanceTicket({
        vehicleCode: String(form.get('vehicleCode')),
        technicianEmail: String(form.get('technicianEmail')),
        description: String(form.get('description')).trim(),
      })
      formElement.reset()
      setNotice(`Ticket #${ticket.id} atribuído a ${ticket.technicianEmail}. Prazo: ${formatDate(ticket.deadlineAt)}.`)
      await refresh()
    } catch (reason) {
      setError(message(reason))
    } finally {
      setBusy(false)
    }
  }

  const eligibleVehicles = vehicles.filter((vehicle) => vehicle.status === 'AVAILABLE' || vehicle.status === 'MAINTENANCE')

  return (
    <div className="space-y-7">
      <header className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="text-[11px] font-bold uppercase tracking-[0.2em] text-sky-700">CoastLine · Operações</p>
          <h1 className="mt-2 text-3xl font-semibold tracking-tight text-slate-900">Tickets de manutenção</h1>
          <p className="mt-2 max-w-2xl text-sm text-slate-500">Abre um pedido, escolhe um técnico e acompanha o prazo contratual calculado pela época na data de abertura.</p>
        </div>
        <button type="button" className="inline-flex items-center gap-2 rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 shadow-sm hover:bg-slate-50" onClick={() => { setLoading(true); void refresh() }} disabled={loading}>
          <RefreshCw className={`h-4 w-4 ${loading ? 'animate-spin' : ''}`} />Atualizar
        </button>
      </header>

      {error && <p role="alert" className="rounded-2xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800">{error}</p>}
      {notice && <p role="status" className="rounded-2xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">{notice}</p>}

      <section className="grid gap-5 xl:grid-cols-[minmax(0,0.9fr)_minmax(0,1.1fr)]">
        <form className="space-y-4 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6" onSubmit={submitTicket}>
          <div className="flex items-center gap-3">
            <span className="grid h-10 w-10 place-items-center rounded-xl bg-amber-50 text-amber-700"><Wrench className="h-5 w-5" /></span>
            <div><h2 className="font-semibold text-slate-900">Abrir e atribuir</h2><p className="text-xs text-slate-500">O veículo fica em manutenção até ser tratado.</p></div>
          </div>
          <label className={labelClass}>Veículo
            <select className={inputClass} name="vehicleCode" required defaultValue="">
              <option value="" disabled>Seleciona um veículo</option>
              {eligibleVehicles.map((vehicle) => <option key={vehicle.code} value={vehicle.code}>{vehicle.code} · {vehicle.status === 'MAINTENANCE' ? 'Em manutenção' : 'Disponível'}{vehicle.hubCode ? ` · ${vehicle.hubCode}` : ''}</option>)}
            </select>
          </label>
          <label className={labelClass}>Técnico responsável
            <select className={inputClass} name="technicianEmail" required defaultValue="">
              <option value="" disabled>Seleciona um técnico</option>
              {technicians.map((technician) => <option key={technician.email} value={technician.email}>{technician.email}</option>)}
            </select>
          </label>
          <label className={labelClass}>Descrição do problema
            <textarea className={`${inputClass} min-h-28 resize-y`} name="description" required maxLength={500} placeholder="Ex.: substituir a bateria e verificar o conector." />
          </label>
          <div className="rounded-xl bg-sky-50 px-4 py-3 text-xs leading-5 text-sky-900">
            <strong>Prazo BR14:</strong> 4 horas na época alta (15 de junho a 15 de setembro); 24 horas nas restantes datas.
          </div>
          <button className={buttonClass} type="submit" disabled={busy || loading || eligibleVehicles.length === 0 || technicians.length === 0}>
            <Wrench className="h-4 w-4" />{busy ? 'A abrir ticket…' : 'Abrir ticket'}
          </button>
          {!loading && technicians.length === 0 && <p className="text-xs text-amber-700">Ainda não há contas com o perfil Técnico. Pede a um administrador que atribua esse perfil.</p>}
          {!loading && eligibleVehicles.length === 0 && <p className="text-xs text-slate-500">Não há veículos disponíveis ou em manutenção para selecionar.</p>}
        </form>

        <section className="space-y-3">
          <div className="flex items-end justify-between gap-3"><div><h2 className="text-lg font-semibold text-slate-900">Tickets abertos</h2><p className="mt-1 text-sm text-slate-500">Ordenados pelo prazo mais próximo.</p></div><span className="rounded-full bg-slate-100 px-3 py-1 text-xs font-semibold text-slate-600">{tickets.filter((ticket) => ticket.status === 'OPEN').length} tickets</span></div>
          {loading ? <div className="rounded-2xl border border-slate-200 bg-white p-6 text-sm text-slate-500">A carregar tickets…</div> : tickets.length === 0 ? <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-8 text-center"><ClipboardList className="mx-auto h-8 w-8 text-slate-300" /><p className="mt-3 text-sm font-medium text-slate-700">Ainda não há tickets de manutenção.</p><p className="mt-1 text-xs text-slate-500">Os tickets que abrires aparecem aqui com o técnico e o prazo SLA.</p></div> : <div className="space-y-3">
            {tickets.filter((ticket) => ticket.status === 'OPEN').map((ticket) => <article key={ticket.id} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div><p className="text-[10px] font-bold uppercase tracking-[0.15em] text-slate-400">Ticket #{ticket.id}</p><h3 className="mt-1 font-semibold text-slate-900">{ticket.vehicleCode}</h3></div>
                <span className={`rounded-full px-3 py-1 text-xs font-semibold ${ticket.slaSeason === 'HIGH' ? 'bg-amber-50 text-amber-800' : 'bg-sky-50 text-sky-800'}`}>{ticket.slaHours} h · {ticket.slaSeason === 'HIGH' ? 'Época alta' : 'Outras épocas'}</span>
              </div>
              <p className="mt-3 text-sm leading-6 text-slate-600">{ticket.description}</p>
              <dl className="mt-4 grid gap-2 border-t border-slate-100 pt-4 text-xs sm:grid-cols-2">
                <div><dt className="text-slate-400">Técnico</dt><dd className="mt-0.5 font-medium text-slate-700">{ticket.technicianEmail}</dd></div>
                <div><dt className="text-slate-400">Prazo</dt><dd className="mt-0.5 font-semibold text-slate-800">{formatDate(ticket.deadlineAt)}</dd></div>
                <div><dt className="text-slate-400">Aberto por</dt><dd className="mt-0.5 text-slate-700">{ticket.openedBy}</dd></div>
                <div><dt className="text-slate-400">Aberto em</dt><dd className="mt-0.5 text-slate-700">{formatDate(ticket.openedAt)}</dd></div>
              </dl>
            </article>)}
          </div>}
        </section>
      </section>
    </div>
  )
}
