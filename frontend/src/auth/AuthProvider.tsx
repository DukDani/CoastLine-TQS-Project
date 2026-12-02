import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { getAccount, login, type Account } from '../api/auth'
import { getToken, setToken } from '../api/client'
import { AuthContext } from './AuthContext'

export default function AuthProvider({ children }: { children: ReactNode }) {
  const [account, setAccount] = useState<Account | null>(null)
  const [loading, setLoading] = useState(() => getToken() !== null)

  // A token from an earlier visit is only trusted once the backend accepts it.
  useEffect(() => {
    if (!getToken()) return
    getAccount()
      .then(setAccount)
      .catch(() => setToken(null))
      .finally(() => setLoading(false))
  }, [])

  const logIn = useCallback(async (email: string, password: string) => {
    setToken(await login(email, password))
    setAccount(await getAccount())
  }, [])

  const logOut = useCallback(() => {
    setToken(null)
    setAccount(null)
  }, [])

  const value = useMemo(() => ({ account, loading, logIn, logOut }), [account, loading, logIn, logOut])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
