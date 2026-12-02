import { useEffect, useState } from 'react'
import { ShieldCheck, UserRound } from 'lucide-react'
import { adminErrorMessage, assignRole, listAccounts } from '../api/admin'
import type { Account, Role } from '../api/auth'
import { assignableRoles, isAdmin, roleLabel } from '../auth/roles'
import { useAuth } from '../auth/useAuth'

interface Feedback {
  email: string
  message: string
  isError: boolean
}

function AccountRow({ account, onSaved }: { account: Account; onSaved: (updated: Account) => void }) {
  const [role, setRole] = useState<Role>(account.role)
  const [saving, setSaving] = useState(false)
  const [feedback, setFeedback] = useState<Feedback | null>(null)

  async function save() {
    setSaving(true)
    setFeedback(null)
    try {
      const updated = await assignRole(account.email, role)
      onSaved(updated)
      setFeedback({ email: account.email, message: `Now ${roleLabel[updated.role].toLowerCase()}. Applies at their next login.`, isError: false })
    } catch (error) {
      setFeedback({ email: account.email, message: adminErrorMessage(error), isError: true })
    } finally {
      setSaving(false)
    }
  }

  return (
    <tr className="align-top">
      <td className="px-5 py-4">
        <span className="inline-flex items-center gap-2 text-sm text-slate-800">
          <UserRound className="h-4 w-4 text-slate-400" aria-hidden="true" />
          {account.email}
        </span>
      </td>
      <td className="px-4 py-4">
        {account.role === 'ADMIN' ? (
          <span className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-600">
            <ShieldCheck className="h-4 w-4 text-sky-600" aria-hidden="true" />
            Admin (cannot be changed)
          </span>
        ) : (
          <div className="space-y-1.5">
            <div className="flex items-center gap-2">
              <select
                aria-label={`Role for ${account.email}`}
                className="min-w-0 flex-1 rounded-lg border border-slate-200 bg-white px-2.5 py-2 text-xs text-slate-700 outline-none transition focus:border-sky-500 focus:ring-2 focus:ring-sky-100"
                value={role}
                disabled={saving}
                onChange={(event) => {
                  setRole(event.target.value as Role)
                  setFeedback(null)
                }}
              >
                {assignableRoles.map((option) => <option key={option} value={option}>{roleLabel[option]}</option>)}
              </select>
              <button
                type="button"
                className="shrink-0 rounded-lg bg-slate-900 px-3 py-2 text-xs font-semibold text-white transition hover:bg-slate-700 disabled:cursor-not-allowed disabled:bg-slate-200 disabled:text-slate-400"
                disabled={role === account.role || saving}
                onClick={save}
              >
                {saving ? 'Saving…' : 'Save'}
              </button>
            </div>
            {feedback && (
              <p role={feedback.isError ? 'alert' : 'status'} className={`text-xs ${feedback.isError ? 'text-rose-700' : 'text-emerald-700'}`}>
                {feedback.message}
              </p>
            )}
          </div>
        )}
      </td>
    </tr>
  )
}

/** US1.2: an admin assigns roles (operator, technician, municipality manager). */
export default function AccountsPage() {
  const { account, loading: authLoading } = useAuth()
  const admin = isAdmin(account)
  const [accounts, setAccounts] = useState<Account[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    if (!admin) return
    listAccounts()
      .then((data) => {
        setAccounts(data)
        setError(null)
      })
      .catch((err: unknown) => setError(adminErrorMessage(err)))
      .finally(() => setLoading(false))
  }, [admin])

  if (authLoading) return null
  if (!admin) {
    return (
      <p role="alert" className="rounded-xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-800">
        Only an admin can manage accounts. Log in with an admin account.
      </p>
    )
  }

  const replace = (updated: Account) =>
    setAccounts((current) => current.map((item) => (item.email === updated.email ? updated : item)))

  return (
    <section className="space-y-6 sm:space-y-8">
      <div>
        <p className="mb-2 text-[11px] font-bold uppercase tracking-[0.2em] text-sky-700">Administration</p>
        <h1 className="text-3xl font-semibold tracking-tight text-slate-950 sm:text-4xl">Accounts</h1>
        <p className="mt-2 max-w-xl text-sm leading-6 text-slate-500">
          Give each person the role they work in. A new role applies from their next login.
        </p>
      </div>

      {error && (
        <p role="alert" className="rounded-xl border border-rose-200 bg-rose-50 p-4 text-sm text-rose-800">{error}</p>
      )}

      <section className="overflow-hidden rounded-2xl border border-slate-200/80 bg-white shadow-[0_8px_30px_rgba(15,23,42,0.04)]">
        {loading ? (
          <div className="space-y-3 p-5" aria-label="Loading accounts">
            <div className="h-10 animate-pulse rounded-lg bg-slate-100" />
            <div className="h-14 animate-pulse rounded-lg bg-slate-50" />
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full min-w-[640px] text-left text-sm" data-testid="accounts-table">
              <thead className="bg-slate-50 text-[10px] font-semibold uppercase tracking-[0.14em] text-slate-500">
                <tr>
                  <th scope="col" className="px-5 py-3.5">Email</th>
                  <th scope="col" className="w-96 px-4 py-3.5">Role</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {accounts.map((item) => <AccountRow key={item.email} account={item} onSaved={replace} />)}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </section>
  )
}
