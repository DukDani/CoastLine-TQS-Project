import axios from 'axios'

/** All backend calls go through /api; Vite proxies it to the backend in dev. */
export const api = axios.create({
  baseURL: '/api',
  timeout: 10_000,
})

const TOKEN_KEY = 'coastline.accessToken'

export function getToken(): string | null {
  return localStorage.getItem(TOKEN_KEY)
}

export function setToken(token: string | null): void {
  if (token) localStorage.setItem(TOKEN_KEY, token)
  else localStorage.removeItem(TOKEN_KEY)
}

// Every request carries the access token once the user has logged in (US1.1).
api.interceptors.request.use((config) => {
  const token = getToken()
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})
