import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { isAxiosError } from 'axios'
import { RefreshCw, Wrench } from 'lucide-react'
import { getMaintenanceTechnicians, openMaintenanceTicket, type MaintenanceTechnician } from '../api/maintenance'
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
    if (status === 403) return 'Só operadores e administradores podem abrir tickets.'
    if (status === 404) return 'O veículo ou o técnico selecionado já não existe.'
    if (status === 409) return 'O veículo não está num estado que permita abrir um ticket.'
    const detail = (error.response?.data as { detail?: string } | undefined)?.detail
    if (detail) return detail
  }
  return 'Não foi possível carregar ou guardar os tickets. Tenta novamente.'
}

export default function MaintenancePage() {
  const { account } = useAuth()
  const [vehicles, setVehicles] = useState<Vehicle[]>([])
  const [technicians, setTechnicians] = useState<MaintenanceTechnician[]>([])
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)

  const refresh = useCallback(async () => {
    if (!canOperateFleet(account)) return
    try {
      const [fleet, staff] = await Promise.all([getVehicles(), getMaintenanceTechnicians()])
      setVehicles(fleet)
      setTechnicians(staff)
      setError(null)
    } catch (reason) {
      setError(message(reason))
    } finally {
      setLoading(false)
    }
  }, [account])

  useEffect(() => {
    if (!canOperateFleet(account)) return
    let active = true
    Promise.all([getVehicles(), getMaintenanceTechnicians()])
      .then(([fleet, staff]) => {
        if (!active) return
        setVehicles(fleet)
        setTechnicians(staff)
      })
      .catch((reason: unknown) => { if (active) setError(message(reason)) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [account])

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
      setNotice(`Ticket #${ticket.id} atribuído a ${ticket.technicianEmail}. Prazo: ${new Intl.DateTimeFormat('pt-PT', { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(ticket.deadlineAt))}.`)
      await refresh()
    } catch (reason) {
      setError(message(reason))
    } finally {
      setBusy(false)
    }
  }

  const eligibleVehicles = vehicles.filter((vehicle) => vehicle.status === 'AVAILABLE' || vehicle.status === 'MAINTENANCE')

  return (
    <div className="mx-auto max-w-3xl space-y-7">
      <header className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="text-[11px] font-bold uppercase tracking-[0.2em] text-sky-700">CoastLine · Operações</p>
          <h1 className="mt-2 text-3xl font-semibold tracking-tight text-slate-900">Tickets de manutenção</h1>
          <p className="mt-2 max-w-2xl text-sm text-slate-500">Abre um pedido, escolhe um técnico e define o prazo contratual calculado pela época na data de abertura.</p>
        </div>
        <button type="button" className="inline-flex items-center gap-2 rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 shadow-sm hover:bg-slate-50" onClick={() => { setLoading(true); void refresh() }} disabled={loading}>
          <RefreshCw className={`h-4 w-4 ${loading ? 'animate-spin' : ''}`} />Atualizar
        </button>
      </header>

      {error && <p role="alert" className="rounded-2xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800">{error}</p>}
      {notice && <p role="status" className="rounded-2xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">{notice}</p>}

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
    </div>
  )
}
