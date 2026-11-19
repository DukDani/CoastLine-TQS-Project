import { BrowserRouter, Route, Routes } from 'react-router-dom'
import Layout from './components/Layout'
import FleetPage from './pages/FleetPage'

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route element={<Layout />}>
          <Route index element={<FleetPage />} />
        </Route>
      </Routes>
    </BrowserRouter>
  )
}
