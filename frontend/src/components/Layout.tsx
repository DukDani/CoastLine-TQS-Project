import { Bike } from 'lucide-react'
import { NavLink, Outlet } from 'react-router-dom'

export default function Layout() {
  return (
    <div className="min-h-screen">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-6xl items-center gap-6 px-4 py-3">
          <NavLink to="/" className="flex items-center gap-2 font-semibold text-sky-700">
            <Bike aria-hidden="true" className="h-6 w-6" />
            CoastLine
          </NavLink>
          <nav className="text-sm text-slate-600">
            <NavLink
              to="/"
              className={({ isActive }) => (isActive ? 'font-medium text-slate-900' : 'hover:text-slate-900')}
            >
              Fleet
            </NavLink>
          </nav>
        </div>
      </header>
      <main className="mx-auto max-w-6xl px-4 py-6">
        <Outlet />
      </main>
    </div>
  )
}
