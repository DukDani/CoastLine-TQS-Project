import { api } from './client'

export type VehicleType = 'E_BIKE' | 'E_SCOOTER' | 'CARGO_BIKE' | 'ADAPTED_BIKE'

export type VehicleStatus =
  | 'AVAILABLE'
  | 'RESERVED'
  | 'IN_USE'
  | 'MAINTENANCE'
  | 'RETIRED'
  | 'INACTIVE'

export interface Vehicle {
  code: string
  type: VehicleType
  status: VehicleStatus
  batteryLevel: number
  locked: boolean
  hubCode: string | null
  lastTelemetryAt: string | null
  fault?: string | null
}

export interface ReservableVehicle {
  code: string
  type: VehicleType
  hubCode: string | null
}

export async function getVehicles(): Promise<Vehicle[]> {
  const { data } = await api.get<Vehicle[]>('/vehicles')
  return data
}

export async function updateVehicleStatus(code: string, status: VehicleStatus): Promise<Vehicle> {
  const { data } = await api.put<Vehicle>(`/vehicles/${encodeURIComponent(code)}/status`, { status })
  return data
}
