import { api } from './client'
import type { Pass } from './passes'

export type ChargeType = 'PASS' | 'DEPOSIT_HOLD' | 'OVERTIME'
/** CHARGED and UNPAID are money owed (only CHARGED was paid); HELD, RELEASED and CAPTURED describe a deposit (BR7). */
export type ChargeStatus = 'CHARGED' | 'UNPAID' | 'HELD' | 'RELEASED' | 'CAPTURED'

/** A trip with its duration and cost so far; the cost is the overtime (BR5). */
export interface DashboardTrip {
  id: number
  vehicleCode: string
  startedAt: string
  endedAt: string | null
  durationMinutes: number
  overtimeMinutes: number
  costCents: number
}

export interface Charge {
  type: ChargeType
  description: string
  amountCents: number
  at: string
  status: ChargeStatus
}

/** US3.4: the tourist's own trips, passes and charges, in euro cents. A deposit hold is not in the total. */
export interface TouristDashboard {
  activeTrip: DashboardTrip | null
  pastTrips: DashboardTrip[]
  currentPass: Pass | null
  passes: Pass[]
  charges: Charge[]
  totalChargedCents: number
}

export async function getMyDashboard(): Promise<TouristDashboard> {
  const { data } = await api.get<TouristDashboard>('/dashboard')
  return data
}
