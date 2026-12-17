import { api } from './client'

export type Season = 'LOW' | 'MID' | 'HIGH' | 'EVENT'

export const seasons: Season[] = ['LOW', 'MID', 'HIGH', 'EVENT']

/** A stretch of the season calendar; both days are included (BR8). */
export interface SeasonPeriod {
  id: number
  season: Season
  startsOn: string
  endsOn: string
  name: string
}

export type SeasonPeriodInput = Omit<SeasonPeriod, 'id'>

/** A zone's vehicle cap in each season (BR3). */
export interface SeasonCaps {
  low: number
  mid: number
  high: number
  event: number
}

export interface Zone {
  code: string
  name: string
  caps: SeasonCaps
  seasonToday: Season
  capToday: number
  parkedNow: number
  hubCodes: string[]
}

export interface Hub {
  code: string
  name: string
  capacity: number
  zoneCode: string | null
}

export async function listSeasonPeriods(): Promise<SeasonPeriod[]> {
  const { data } = await api.get<SeasonPeriod[]>('/seasons/periods')
  return data
}

export async function addSeasonPeriod(period: SeasonPeriodInput): Promise<SeasonPeriod> {
  const { data } = await api.post<SeasonPeriod>('/seasons/periods', period)
  return data
}

export async function changeSeasonPeriod(id: number, period: SeasonPeriodInput): Promise<SeasonPeriod> {
  const { data } = await api.put<SeasonPeriod>(`/seasons/periods/${id}`, period)
  return data
}

export async function removeSeasonPeriod(id: number): Promise<void> {
  await api.delete(`/seasons/periods/${id}`)
}

export async function listZones(): Promise<Zone[]> {
  const { data } = await api.get<Zone[]>('/zones')
  return data
}

export async function addZone(code: string, name: string, caps: SeasonCaps): Promise<Zone> {
  const { data } = await api.post<Zone>('/zones', { code, name, caps })
  return data
}

export async function changeZone(code: string, name: string, caps: SeasonCaps): Promise<Zone> {
  const { data } = await api.put<Zone>(`/zones/${encodeURIComponent(code)}`, { name, caps })
  return data
}

export async function putHubIntoZone(zoneCode: string, hubCode: string): Promise<void> {
  await api.put(`/zones/${encodeURIComponent(zoneCode)}/hubs/${encodeURIComponent(hubCode)}`)
}

export async function takeHubOutOfZone(zoneCode: string, hubCode: string): Promise<void> {
  await api.delete(`/zones/${encodeURIComponent(zoneCode)}/hubs/${encodeURIComponent(hubCode)}`)
}

export async function listHubs(): Promise<Hub[]> {
  const { data } = await api.get<Hub[]>('/hubs')
  return data
}

/** A zone's speed limit (BR12); `ownLimit` is false when it follows the limit for other roads. */
export interface ZoneSpeedLimit {
  zoneCode: string
  zoneName: string
  speedLimitKmh: number
  ownLimit: boolean
}

/** US4.2: the maximum trip duration (BR5) and the speed limits (BR12). */
export interface TripRules {
  maxTripDurationMinutes: number
  defaultSpeedLimitKmh: number
  zones: ZoneSpeedLimit[]
}

export async function getTripRules(): Promise<TripRules> {
  const { data } = await api.get<TripRules>('/rules')
  return data
}

export async function changeTripRules(maxTripDurationMinutes: number, defaultSpeedLimitKmh: number): Promise<TripRules> {
  const { data } = await api.put<TripRules>('/rules', { maxTripDurationMinutes, defaultSpeedLimitKmh })
  return data
}

/** `null` makes the zone follow the limit for other roads. */
export async function changeZoneSpeedLimit(code: string, speedLimitKmh: number | null): Promise<void> {
  await api.put(`/zones/${encodeURIComponent(code)}/speed-limit`, { speedLimitKmh })
}
