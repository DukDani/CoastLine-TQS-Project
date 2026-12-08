import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { getAccount, login, type Account } from '../api/auth'
import { getToken, setToken } from '../api/client'
import { AuthContext } from './AuthContext'

export default function AuthProvider({ children }: { children: ReactNode }) {
  const [account, setAccount] = useState<Account | null>(null)
  const [loading, setLoading] = useState(() => getToken() !== null)

  // A token from an earlier visit is only trusted once the backend accepts it.
  useEffect(() => {
    const handleExpiredSession = () => setAccount(null)
    window.addEventListener('coastline:session-expired', handleExpiredSession)
    return () => window.removeEventListener('coastline:session-expired', handleExpiredSession)
  }, [])

  useEffect(() => {
    if (!getToken()) return
    getAccount()
      .then(setAccount)
      .catch(() => setToken(null))
      .finally(() => setLoading(false))
  }, [])

  useEffect(() => {
    const validateWhenReturning = () => {
      if (document.visibilityState !== 'visible' || !getToken()) return
      void getAccount().then(setAccount).catch(() => undefined)
    }
    window.addEventListener('focus', validateWhenReturning)
    document.addEventListener('visibilitychange', validateWhenReturning)
    return () => {
      window.removeEventListener('focus', validateWhenReturning)
      document.removeEventListener('visibilitychange', validateWhenReturning)
    }
  }, [])

  useEffect(() => {
    if (!account?.email) return
    let active = true
    const validate = () => {
      void getAccount().then((current) => {
        if (active) setAccount(current)
      }).catch(() => undefined)
    }
    const timer = window.setInterval(validate, 10_000)
    return () => {
      active = false
      window.clearInterval(timer)
    }
  }, [account?.email])

  const logIn = useCallback(async (email: string, password: string) => {
    setToken(await login(email, password))
    try {
      const currentAccount = await getAccount()
      setAccount(currentAccount)
      setLoading(false)
      return currentAccount
    } catch (error) {
      setToken(null)
      setAccount(null)
      setLoading(false)
      throw error
    }
  }, [])

  const logOut = useCallback(() => {
    setToken(null)
    setAccount(null)
  }, [])

  const value = useMemo(() => ({ account, loading, logIn, logOut }), [account, loading, logIn, logOut])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
