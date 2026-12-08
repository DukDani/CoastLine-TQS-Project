import { api } from './client'
import type { ReservableVehicle, VehicleType } from './vehicles'

export interface Booking {
  id: number
  vehicleCode: string
  startsAt: string
  endsAt: string
  status: 'BOOKED' | 'UNLOCKED' | 'EXPIRED'
}

export interface Trip {
  id: number
  vehicleCode: string
  startedAt: string
  endedAt: string | null
}

export async function getMyBookings(): Promise<Booking[]> {
  const { data } = await api.get<Booking[]>('/bookings')
  return data
}

export async function getMyTrips(): Promise<Trip[]> {
  const { data } = await api.get<Trip[]>('/trips')
  return data
}

export async function getAvailableVehicles(hub?: string, type?: VehicleType): Promise<ReservableVehicle[]> {
  const { data } = await api.get<ReservableVehicle[]>('/vehicles/available', { params: { hub, type } })
  return data
}

export async function bookVehicle(vehicleCode: string, startsAt: string, endsAt: string): Promise<Booking> {
  const { data } = await api.post<Booking>('/bookings', { vehicleCode, startsAt, endsAt })
  return data
}

export async function unlockBooking(id: number): Promise<Trip> {
  const { data } = await api.post<Trip>(`/bookings/${id}/unlock`)
  return data
}

export async function startTrip(vehicleCode: string): Promise<Trip> {
  const { data } = await api.post<Trip>('/trips', { vehicleCode })
  return data
}

export async function finishTrip(id: number): Promise<Trip> {
  const { data } = await api.post<Trip>(`/trips/${id}/end`)
  return data
}
