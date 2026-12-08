import { createContext } from 'react'
import type { Account } from '../api/auth'

export interface AuthState {
  /** null when nobody is logged in */
  account: Account | null
  /** true while a stored token is being checked on page load */
  loading: boolean
  logIn: (email: string, password: string) => Promise<Account>
  logOut: () => void
}

export const AuthContext = createContext<AuthState | null>(null)
