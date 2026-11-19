import axios from 'axios'

/** All backend calls go through /api; Vite proxies it to the backend in dev. */
export const api = axios.create({
  baseURL: '/api',
  timeout: 10_000,
})
