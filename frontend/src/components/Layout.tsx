import { Activity, Bike, CalendarRange, ChartNoAxesCombined, ChevronRight, LayoutDashboard, LogOut, Ticket, UsersRound, UserRound, Wrench, Zap } from 'lucide-react'
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { canManageSeasonalRules, canOperateFleet, canViewKpis, isAdmin, isTechnician, roleLabel } from '../auth/roles'
import { useAuth } from '../auth/useAuth'
import ThemeToggle from './ThemeToggle'

/** Logged-in email and role, and log out; or the links to log in and sign up (US1.1, US1.2). */
function AccountMenu() {
  const { account, loading, logOut } = useAuth()
  const navigate = useNavigate()
  if (loading) return null
  if (!account) {
    return (
      <div className="ml-3 flex items-center gap-2 text-xs font-semibold">
        <Link to="/login" className="rounded-full px-3 py-1.5 text-slate-600 hover:bg-slate-100">Log in</Link>
        <Link to="/signup" className="rounded-full bg-sky-600 px-3 py-1.5 text-white hover:bg-sky-700">Sign up</Link>
      </div>
    )
  }
  function handleLogOut() {
    logOut()
    navigate('/login', { replace: true })
  }
  return (
    <div className="ml-3 flex items-center gap-2 text-xs font-medium text-slate-600">
      <UserRound className="h-4 w-4 text-slate-400" aria-hidden="true" />
      <span className="hidden max-w-48 truncate sm:inline" title={account.email}>{account.email}</span>
      <span className="rounded-full bg-slate-100 px-2 py-0.5 text-[10px] font-semibold uppercase tracking-wide text-slate-600">
        {roleLabel[account.role]}
      </span>
      <button type="button" onClick={handleLogOut} className="flex items-center gap-1 rounded-full px-2.5 py-1.5 hover:bg-slate-100" aria-label="Log out">
        <LogOut className="h-4 w-4" aria-hidden="true" />
        <span className="hidden sm:inline">Log out</span>
      </button>
    </div>
  )
}

const navLinkClass = ({ isActive }: { isActive: boolean }) =>
  `group flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm transition ${isActive ? 'bg-sky-400/15 font-semibold text-sky-200 ring-1 ring-inset ring-sky-300/15' : 'text-slate-400 hover:bg-white/5 hover:text-white'}`

export default function Layout() {
  const { account } = useAuth()
  const { pathname } = useLocation()
  return (
    <div className="app-shell min-h-screen bg-[#f5f7fb] text-slate-900">
      <aside className="fixed inset-y-0 left-0 z-20 hidden w-64 flex-col border-r border-slate-800 bg-[#101b2b] text-white lg:flex">
        <div className="flex h-[76px] items-center gap-3 border-b border-white/10 px-6">
          <div className="grid h-10 w-10 place-items-center rounded-xl bg-sky-400 text-[#102033] shadow-lg shadow-sky-950/20">
            <Bike className="h-5 w-5" aria-hidden="true" />
          </div>
          <div>
            <p className="text-sm font-bold tracking-wide">CoastLine</p>
            <p className="mt-0.5 text-[10px] font-medium uppercase tracking-[0.16em] text-slate-400">Fleet operations</p>
          </div>
        </div>

        <div className="px-4 pt-8">
          <p className="px-3 text-[10px] font-bold uppercase tracking-[0.18em] text-slate-500">Workspace</p>
          <nav className="mt-3 space-y-1" aria-label="Main navigation">
            {(!account || canOperateFleet(account)) && <NavLink to="/" end className={navLinkClass}>
              <Bike className="h-4 w-4" aria-hidden="true" />
              {account ? 'Fleet overview' : 'Vehicles to reserve'}
              <ChevronRight className="ml-auto h-4 w-4 opacity-40" aria-hidden="true" />
            </NavLink>}
            {(!account || account.role === 'TOURIST') && (
              <NavLink to="/passes" className={navLinkClass}>
                <Ticket className="h-4 w-4" aria-hidden="true" />
                Passes and prices
                <ChevronRight className="ml-auto h-4 w-4 opacity-40" aria-hidden="true" />
              </NavLink>
            )}
            {account?.role === 'TOURIST' && (
              <NavLink to="/rides" className={navLinkClass}>
                <Zap className="h-4 w-4" aria-hidden="true" />
                Find a ride
                <ChevronRight className="ml-auto h-4 w-4 opacity-40" aria-hidden="true" />
              </NavLink>
            )}
            {account?.role === 'TOURIST' && (
              <NavLink to="/dashboard" className={navLinkClass}>
                <LayoutDashboard className="h-4 w-4" aria-hidden="true" />
                My dashboard
                <ChevronRight className="ml-auto h-4 w-4 opacity-40" aria-hidden="true" />
              </NavLink>
            )}
            {canOperateFleet(account) && (
              <NavLink to="/operations" className={navLinkClass}>
                <Wrench className="h-4 w-4" aria-hidden="true" />
                Fleet operations
                <ChevronRight className="ml-auto h-4 w-4 opacity-40" aria-hidden="true" />
              </NavLink>
            )}
            {(canOperateFleet(account) || isTechnician(account)) && (
              <NavLink to="/maintenance" className={navLinkClass}>
                <Wrench className="h-4 w-4" aria-hidden="true" />
                Maintenance tickets
                <ChevronRight className="ml-auto h-4 w-4 opacity-40" aria-hidden="true" />
              </NavLink>
            )}
            {isAdmin(account) && (
              <NavLink to="/accounts" className={navLinkClass}>
                <UsersRound className="h-4 w-4" aria-hidden="true" />
                Accounts
                <ChevronRight className="ml-auto h-4 w-4 opacity-40" aria-hidden="true" />
              </NavLink>
            )}
            {canViewKpis(account) && (
              <NavLink to="/kpis" className={navLinkClass}>
                <ChartNoAxesCombined className="h-4 w-4" aria-hidden="true" />
                KPIs & monitoring
                <ChevronRight className="ml-auto h-4 w-4 opacity-40" aria-hidden="true" />
              </NavLink>
            )}
            {canManageSeasonalRules(account) && (
              <NavLink to="/rules" className={navLinkClass}>
                <CalendarRange className="h-4 w-4" aria-hidden="true" />
                Seasonal rules
                <ChevronRight className="ml-auto h-4 w-4 opacity-40" aria-hidden="true" />
              </NavLink>
            )}
          </nav>
        </div>

        <div className="mt-auto p-4">
          <div className="rounded-2xl border border-white/10 bg-white/[0.04] p-4">
            <div className="flex items-center gap-2 text-xs font-semibold text-slate-200">
              <Activity className="h-4 w-4 text-emerald-400" aria-hidden="true" />
              System connected
            </div>
            <p className="mt-2 text-[11px] leading-5 text-slate-400">Telemetry and vehicle operations are available.</p>
          </div>
          <p className="px-1 pt-4 text-[10px] text-slate-600">CoastLine · Operations console</p>
        </div>
      </aside>

      <div className="min-w-0 lg:pl-64">
        <header className="sticky top-0 z-10 flex h-[68px] items-center justify-between border-b border-slate-200/80 bg-white/90 px-4 backdrop-blur-xl sm:px-6 lg:px-9">
          <NavLink to={account?.role === 'TOURIST' ? '/rides' : isTechnician(account) ? '/maintenance' : canViewKpis(account) ? '/kpis' : '/'} className="flex items-center gap-2.5 font-semibold text-slate-900 lg:hidden">
            <span className="grid h-9 w-9 place-items-center rounded-xl bg-sky-600 text-white">
              <Bike className="h-5 w-5" aria-hidden="true" />
            </span>
            CoastLine
          </NavLink>
          <div className="hidden text-xs text-slate-500 lg:block">Operations <span className="mx-2 text-slate-300">/</span> {pathname === '/accounts' ? 'Accounts' : pathname === '/kpis' ? 'KPIs & monitoring' : pathname === '/rules' ? 'Seasonal rules' : pathname === '/dashboard' ? 'My dashboard' : pathname === '/rides' ? 'Find a ride' : pathname === '/passes' ? 'Passes and prices' : pathname === '/operations' ? 'Fleet operations' : pathname === '/maintenance' ? 'Maintenance tickets' : 'Fleet'}</div>
          {account?.role === 'TOURIST' && (
            <NavLink to="/rides" className="ml-2 rounded-full bg-sky-50 px-3 py-1.5 text-xs font-semibold text-sky-800 hover:bg-sky-100 lg:hidden">Find a ride</NavLink>
          )}
          {account?.role === 'TOURIST' && (
            <NavLink to="/dashboard" className="ml-2 rounded-full px-3 py-1.5 text-xs font-semibold text-slate-600 hover:bg-slate-100 lg:hidden">Dashboard</NavLink>
          )}
          {(!account || account.role === 'TOURIST') && (
            <NavLink to="/passes" className="ml-2 rounded-full px-3 py-1.5 text-xs font-semibold text-slate-600 hover:bg-slate-100 lg:hidden">Passes</NavLink>
          )}
          {canOperateFleet(account) && (
            <NavLink to="/operations" className="ml-2 rounded-full bg-slate-100 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-200 lg:hidden">Operations</NavLink>
          )}
          {(canOperateFleet(account) || isTechnician(account)) && (
            <NavLink to="/maintenance" className="ml-2 rounded-full bg-slate-100 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-200 lg:hidden">Maintenance</NavLink>
          )}
          {isAdmin(account) && (
            <NavLink to="/accounts" className="ml-3 rounded-full px-3 py-1.5 text-xs font-semibold text-slate-600 hover:bg-slate-100 lg:hidden">
              Accounts
            </NavLink>
          )}
          {canViewKpis(account) && (
            <NavLink to="/kpis" className="ml-2 rounded-full px-3 py-1.5 text-xs font-semibold text-slate-600 hover:bg-slate-100 lg:hidden">
              KPIs
            </NavLink>
          )}
          {canManageSeasonalRules(account) && (
            <NavLink to="/rules" className="ml-2 rounded-full px-3 py-1.5 text-xs font-semibold text-slate-600 hover:bg-slate-100 lg:hidden">
              Rules
            </NavLink>
          )}
          <div className="ml-auto flex items-center gap-2.5 rounded-full border border-slate-200 bg-white px-3 py-1.5 text-xs font-medium text-slate-600 shadow-sm">
            <span className="h-2 w-2 rounded-full bg-emerald-500" aria-hidden="true" />
            Online
          </div>
          <ThemeToggle className="ml-2" />
          <AccountMenu />
        </header>

        <main className="mx-auto w-full max-w-[1440px] px-4 py-6 sm:px-6 sm:py-8 lg:px-9 lg:py-9">
          <Outlet />
          {pathname === '/' && (
            <footer className="mt-8 border-t border-slate-200/80 pt-4 text-[11px] text-slate-400">
              Fleet data refreshes automatically.
            </footer>
          )}
        </main>
      </div>
    </div>
  )
}
