import { isAxiosError } from 'axios'
import type { Account, Role } from './auth'
import { api } from './client'

/** US1.2, admin only. */
export async function listAccounts(): Promise<Account[]> {
  const { data } = await api.get<Account[]>('/admin/users')
  return data
}

export async function assignRole(email: string, role: Role): Promise<Account> {
  const { data } = await api.put<Account>(`/admin/users/${encodeURIComponent(email)}/role`, { role })
  return data
}

export function adminErrorMessage(error: unknown): string {
  if (isAxiosError(error)) {
    const status = error.response?.status
    if (status === 401) return 'Your session has expired. Log in again.'
    if (status === 403) return 'Only an admin can manage accounts.'
    const detail = (error.response?.data as { detail?: string } | undefined)?.detail
    if (detail && (status === 400 || status === 404 || status === 409)) return detail
  }
  return 'Something went wrong. Please try again.'
}
