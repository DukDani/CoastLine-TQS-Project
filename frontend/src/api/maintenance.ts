import { api } from './client'

export type MaintenanceSlaSeason = 'HIGH' | 'OTHER'
export type MaintenanceTicketStatus = 'OPEN' | 'CLOSED'

export interface MaintenanceTechnician {
  email: string
}

export interface MaintenanceTicket {
  id: number
  vehicleCode: string
  description: string
  openedBy: string
  technicianEmail: string
  slaSeason: MaintenanceSlaSeason
  slaHours: number
  openedAt: string
  deadlineAt: string
  status: MaintenanceTicketStatus
}

export interface NewMaintenanceTicket {
  vehicleCode: string
  technicianEmail: string
  description: string
}

export async function getMaintenanceTickets(): Promise<MaintenanceTicket[]> {
  const { data } = await api.get<MaintenanceTicket[]>('/maintenance/tickets')
  return data
}

export async function getMaintenanceTechnicians(): Promise<MaintenanceTechnician[]> {
  const { data } = await api.get<MaintenanceTechnician[]>('/maintenance/technicians')
  return data
}

export async function openMaintenanceTicket(ticket: NewMaintenanceTicket): Promise<MaintenanceTicket> {
  const { data } = await api.post<MaintenanceTicket>('/maintenance/tickets', ticket)
  return data
}

export async function completeMaintenanceTicket(ticketId: number): Promise<MaintenanceTicket> {
  const { data } = await api.patch<MaintenanceTicket>(`/maintenance/tickets/${ticketId}/complete`)
  return data
}
