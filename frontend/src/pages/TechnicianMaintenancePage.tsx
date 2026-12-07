import { useCallback, useEffect, useState } from 'react'
import { isAxiosError } from 'axios'
import { CheckCircle2, ClipboardList, RefreshCw, Wrench } from 'lucide-react'
import { completeMaintenanceTicket, getMaintenanceTickets, type MaintenanceTicket } from '../api/maintenance'

function formatDate(value: string): string {
  return new Intl.DateTimeFormat('pt-PT', { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(value))
}

export default function TechnicianMaintenancePage() {
  const [tickets, setTickets] = useState<MaintenanceTicket[]>([])
  const [loading, setLoading] = useState(true)
  const [workingId, setWorkingId] = useState<number | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)

  const refresh = useCallback(async () => {
    try {
      setTickets(await getMaintenanceTickets())
      setError(null)
    } catch (reason) {
      const status = isAxiosError(reason) ? reason.response?.status : undefined
      setError(status === 401 ? 'A sessão expirou. Inicia sessão novamente.' : 'Não foi possível carregar os teus tickets.')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    let active = true
    getMaintenanceTickets()
      .then((items) => { if (active) setTickets(items) })
      .catch((reason: unknown) => {
        if (!active) return
        const status = isAxiosError(reason) ? reason.response?.status : undefined
        setError(status === 401 ? 'A sessão expirou. Inicia sessão novamente.' : 'Não foi possível carregar os teus tickets.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [])

  async function complete(ticketId: number) {
    setWorkingId(ticketId)
    setError(null)
    setNotice(null)
    try {
      const updated = await completeMaintenanceTicket(ticketId)
      setTickets((current) => current.map((ticket) => ticket.id === ticketId ? updated : ticket))
      setNotice(`Reparação do veículo ${updated.vehicleCode} registada. O veículo voltou a ficar disponível.`)
    } catch (reason) {
      const status = isAxiosError(reason) ? reason.response?.status : undefined
      setError(status === 403 ? 'Este ticket está atribuído a outro técnico.' : status === 409 ? 'Este ticket já foi fechado.' : 'Não foi possível concluir a reparação.')
    } finally {
      setWorkingId(null)
    }
  }

  const openTickets = tickets.filter((ticket) => ticket.status === 'OPEN')
  const closedTickets = tickets.filter((ticket) => ticket.status === 'CLOSED')

  return (
    <div className="space-y-7">
      <header className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="text-[11px] font-bold uppercase tracking-[0.2em] text-sky-700">CoastLine · Oficina</p>
          <h1 className="mt-2 text-3xl font-semibold tracking-tight text-slate-900">As minhas reparações</h1>
          <p className="mt-2 max-w-2xl text-sm text-slate-500">Consulta os tickets que te foram atribuídos e regista quando a reparação estiver concluída.</p>
        </div>
        <button type="button" className="inline-flex items-center gap-2 rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 shadow-sm transition hover:bg-slate-50 disabled:opacity-60" onClick={() => { setLoading(true); void refresh() }} disabled={loading}>
          <RefreshCw className={`h-4 w-4 ${loading ? 'animate-spin' : ''}`} />Atualizar
        </button>
      </header>

      {error && <p role="alert" className="rounded-2xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800">{error}</p>}
      {notice && <p role="status" className="rounded-2xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">{notice}</p>}

      <section className="space-y-3">
        <div className="flex items-end justify-between gap-3"><div><h2 className="text-lg font-semibold text-slate-900">Por reparar</h2><p className="mt-1 text-sm text-slate-500">Tickets abertos atribuídos à tua conta, ordenados pelo prazo.</p></div><span className="rounded-full bg-amber-50 px-3 py-1 text-xs font-semibold text-amber-800">{openTickets.length} pendentes</span></div>
        {loading ? <div className="rounded-2xl border border-slate-200 bg-white p-6 text-sm text-slate-500">A carregar tickets…</div> : openTickets.length === 0 ? <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-8 text-center"><ClipboardList className="mx-auto h-8 w-8 text-slate-300" /><p className="mt-3 text-sm font-medium text-slate-700">Não tens reparações pendentes.</p></div> : <div className="grid gap-4 xl:grid-cols-2">
          {openTickets.map((ticket) => <article key={ticket.id} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
            <div className="flex flex-wrap items-start justify-between gap-3"><div><p className="text-[10px] font-bold uppercase tracking-[0.15em] text-slate-400">Ticket #{ticket.id}</p><h3 className="mt-1 text-lg font-semibold text-slate-900">{ticket.vehicleCode}</h3></div><span className={`rounded-full px-3 py-1 text-xs font-semibold ${ticket.slaSeason === 'HIGH' ? 'bg-amber-50 text-amber-800' : 'bg-sky-50 text-sky-800'}`}>Prazo {ticket.slaHours} h · {ticket.slaSeason === 'HIGH' ? 'Época alta' : 'Época normal'}</span></div>
            <p className="mt-3 text-sm leading-6 text-slate-600">{ticket.description}</p>
            <dl className="mt-4 grid gap-3 border-t border-slate-100 pt-4 text-xs sm:grid-cols-2"><div><dt className="text-slate-400">Prazo limite</dt><dd className="mt-0.5 font-semibold text-slate-800">{formatDate(ticket.deadlineAt)}</dd></div><div><dt className="text-slate-400">Aberto por</dt><dd className="mt-0.5 text-slate-700">{ticket.openedBy}</dd></div></dl>
            <button type="button" className="mt-5 inline-flex items-center gap-2 rounded-xl bg-sky-600 px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-sky-700 disabled:opacity-60" disabled={workingId !== null} onClick={() => void complete(ticket.id)}><CheckCircle2 className="h-4 w-4" />{workingId === ticket.id ? 'A registar…' : 'Registar reparação concluída'}</button>
          </article>)}
        </div>}
      </section>

      {closedTickets.length > 0 && <section className="space-y-3"><h2 className="text-lg font-semibold text-slate-900">Reparações concluídas</h2><div className="overflow-hidden rounded-2xl border border-slate-200 bg-white"><div className="divide-y divide-slate-100">{closedTickets.map((ticket) => <div key={ticket.id} className="flex flex-wrap items-center justify-between gap-3 px-5 py-4"><div className="flex items-center gap-3"><Wrench className="h-4 w-4 text-emerald-600" /><div><p className="text-sm font-semibold text-slate-800">{ticket.vehicleCode} · {ticket.description}</p><p className="mt-1 text-xs text-slate-500">Ticket #{ticket.id} · Prazo original {formatDate(ticket.deadlineAt)}</p></div></div><span className="rounded-full bg-emerald-50 px-3 py-1 text-xs font-semibold text-emerald-700">Concluído</span></div>)}</div></div></section>}
    </div>
  )
}
