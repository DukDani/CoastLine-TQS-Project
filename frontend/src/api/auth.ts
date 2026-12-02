import { isAxiosError } from 'axios'
import { api } from './client'

export type Role = 'TOURIST' | 'OPERATOR' | 'TECHNICIAN' | 'MUNICIPALITY_MANAGER' | 'ADMIN'

export interface Account {
  email: string
  role: Role
}

export interface SignUpData {
  email: string
  password: string
  /** ISO date, e.g. 1996-03-10 */
  birthDate: string
}

interface TokenResponse {
  accessToken: string
  tokenType: string
  expiresIn: number
}

export async function signUp(data: SignUpData): Promise<Account> {
  const { data: account } = await api.post<Account>('/auth/signup', data)
  return account
}

export async function login(email: string, password: string): Promise<string> {
  const { data } = await api.post<TokenResponse>('/auth/login', { email, password })
  return data.accessToken
}

export async function getAccount(): Promise<Account> {
  const { data } = await api.get<Account>('/auth/me')
  return data
}

/** The backend answers errors as ProblemDetail ({ detail }). Falls back to a generic message. */
export function errorMessage(error: unknown): string {
  if (isAxiosError(error)) {
    const status = error.response?.status
    if (status === 409) return 'This email is already registered.'
    if (status === 401) return 'Invalid email or password.'
    const detail = (error.response?.data as { detail?: string } | undefined)?.detail
    if (status === 400 && detail && !detail.startsWith('Invalid request content')) return detail
    if (status === 400) return 'Please check the fields and try again.'
  }
  return 'Something went wrong. Please try again.'
}
