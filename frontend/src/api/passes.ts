import { api } from './client'

export type PassProduct = 'SINGLE_TRIP' | 'DAY' | 'THREE_DAY' | 'SEVEN_DAY'
export type Season = 'LOW' | 'MID' | 'HIGH' | 'EVENT'
export type PassStatus = 'NOT_STARTED' | 'ACTIVE' | 'USED' | 'EXPIRED'

export interface PassOffer {
  product: PassProduct
  days: number
  priceCents: number
}

/** Today's season (BR8) and every product at today's price, in euro cents (US2.1). */
export interface PassOffers {
  date: string
  season: Season
  currency: string
  offers: PassOffer[]
}

export interface Pass {
  id: number
  product: PassProduct
  season: Season
  priceCents: number
  purchasedAt: string
  startedAt: string | null
  validUntil: string | null
  status: PassStatus
}

export async function getPassOffers(): Promise<PassOffers> {
  const { data } = await api.get<PassOffers>('/passes/offers')
  return data
}

export async function getMyPasses(): Promise<Pass[]> {
  const { data } = await api.get<Pass[]>('/passes')
  return data
}

/** {@code paymentMethod} is the payment provider's token for a card, never a card number. */
export async function buyPass(product: PassProduct, paymentMethod: string): Promise<Pass> {
  const { data } = await api.post<Pass>('/passes', { product, paymentMethod })
  return data
}
