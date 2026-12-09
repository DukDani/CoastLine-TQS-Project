import { BrowserRouter, Navigate, Outlet, Route, Routes, useLocation } from 'react-router-dom'
import AuthProvider from './auth/AuthProvider'
import { canAccessPath, homeForRole } from './auth/roles'
import { useAuth } from './auth/useAuth'
import Layout from './components/Layout'
import AccountsPage from './pages/AccountsPage'
import FleetPage from './pages/FleetPage'
import KpisPage from './pages/KpisPage'
import LoginPage from './pages/LoginPage'
import SignUpPage from './pages/SignUpPage'
import RidesPage from './pages/RidesPage'
import OperationsPage from './pages/OperationsPage'
import PassesPage from './pages/PassesPage'
import DashboardPage from './pages/DashboardPage'
import MaintenancePage from './pages/MaintenancePage'
import AvailableVehiclesPage from './pages/AvailableVehiclesPage'
import TechnicianMaintenancePage from './pages/TechnicianMaintenancePage'
import SeasonalRulesPage from './pages/SeasonalRulesPage'

function RequireAuth() {
  const { account, loading } = useAuth()
  const location = useLocation()

  if (loading) {
    return <div className="grid min-h-screen place-items-center text-sm text-slate-500">Checking your session…</div>
  }
  if (!account) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />
  }
  return <Outlet />
}

function RequireRole({ path }: { path: string }) {
  const { account, loading } = useAuth()
  if (loading) return <div className="grid min-h-screen place-items-center text-sm text-slate-500">A validar sessão…</div>
  if (!account) return <Navigate to="/login" replace state={{ from: path }} />
  if (!canAccessPath(account, path)) return <Navigate to={homeForRole(account)} replace />
  return <Outlet />
}

function RoleHome() {
  const { account, loading } = useAuth()
  if (loading) return <div className="grid min-h-screen place-items-center text-sm text-slate-500">A validar sessão…</div>
  if (!account) return <AvailableVehiclesPage />
  if (account.role !== 'OPERATOR' && account.role !== 'ADMIN') {
    return <Navigate to={homeForRole(account)} replace />
  }
  return <FleetPage />
}

function MaintenanceHome() {
  const { account } = useAuth()
  if (account?.role === 'TECHNICIAN') return <TechnicianMaintenancePage />
  return <MaintenancePage />
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/signup" element={<SignUpPage />} />
          <Route path="/login" element={<LoginPage />} />
          <Route element={<Layout />}>
            <Route index element={<RoleHome />} />
            {/* prices are public too (US2.1): compare before signing up; buying needs a tourist login */}
            <Route path="/passes" element={<PassesPage />} />
            <Route element={<RequireAuth />}>
              <Route element={<RequireRole path="/rides" />}>
              <Route path="/rides" element={<RidesPage />} />
              </Route>
              <Route element={<RequireRole path="/dashboard" />}>
              <Route path="/dashboard" element={<DashboardPage />} />
              </Route>
              <Route element={<RequireRole path="/operations" />}>
              <Route path="/operations" element={<OperationsPage />} />
              </Route>
              <Route element={<RequireRole path="/maintenance" />}>
              <Route path="/maintenance" element={<MaintenanceHome />} />
              </Route>
              <Route element={<RequireRole path="/accounts" />}>
              <Route path="/accounts" element={<AccountsPage />} />
              </Route>
              <Route element={<RequireRole path="/kpis" />}>
              <Route path="/kpis" element={<KpisPage />} />
              </Route>
              <Route element={<RequireRole path="/rules" />}>
              <Route path="/rules" element={<SeasonalRulesPage />} />
              </Route>
            </Route>
          </Route>
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  )
}
