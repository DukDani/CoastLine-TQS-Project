import { api } from './client'
import type { Vehicle, VehicleStatus, VehicleType } from './vehicles'

export interface HubFleetStatus {
  code: string
  name: string
  capacity: number
  vehicles: Partial<Record<VehicleStatus, number>>
}

export interface HubInput {
  code: string
  name: string
  latitude: number
  longitude: number
  capacity: number
}

export async function getHubFleetStatus(): Promise<HubFleetStatus[]> {
  const { data } = await api.get<HubFleetStatus[]>('/fleet/status')
  return data
}

export async function registerHub(hub: HubInput): Promise<HubInput> {
  const { data } = await api.post<HubInput>('/hubs', hub)
  return data
}

export async function registerVehicle(vehicle: { code: string; type: VehicleType; hubCode: string }): Promise<Vehicle> {
  const { data } = await api.post<Vehicle>('/vehicles', vehicle)
  return data
}
