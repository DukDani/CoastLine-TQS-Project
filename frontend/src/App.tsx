import { BrowserRouter, Navigate, Outlet, Route, Routes, useLocation } from 'react-router-dom'
import AuthProvider from './auth/AuthProvider'
import { useAuth } from './auth/useAuth'
import Layout from './components/Layout'
import AccountsPage from './pages/AccountsPage'
import FleetPage from './pages/FleetPage'
import KpisPage from './pages/KpisPage'
import LoginPage from './pages/LoginPage'
import SignUpPage from './pages/SignUpPage'
import RidesPage from './pages/RidesPage'
import OperationsPage from './pages/OperationsPage'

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

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/signup" element={<SignUpPage />} />
          <Route path="/login" element={<LoginPage />} />
          <Route element={<Layout />}>
            {/* the fleet stays public, like GET /api/vehicles: visitors see what is available before signing up */}
            <Route index element={<FleetPage />} />
            <Route element={<RequireAuth />}>
              <Route path="/rides" element={<RidesPage />} />
              <Route path="/operations" element={<OperationsPage />} />
              <Route path="/accounts" element={<AccountsPage />} />
              <Route path="/kpis" element={<KpisPage />} />
            </Route>
          </Route>
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  )
}
