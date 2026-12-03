import { api } from './client'

export type KpiSeason = 'LOW' | 'MID' | 'HIGH' | 'EVENT' | 'CUSTOM'

export interface TechnicalMetrics {
  apiP95Millis: number | null
  apiRequestCount: number
  apiP95TargetMillis: number
  http5xxRatePercent: number | null
  http5xxRateTargetPercent: number
  telemetryLagP95Seconds: number | null
  telemetrySampleCount: number
  telemetryLagP95TargetSeconds: number
  measuredAt: string
}

export interface KpiReport {
  from: string
  to: string
  season: KpiSeason
  utilizationPercent: number | null
  availabilityPercent: number | null
  availabilityTargetPercent: number
  tripsPerDay: number | null
  averageRepairHours: number | null
  historyComplete: boolean
  historyAvailableFrom: string | null
  technicalMetrics: TechnicalMetrics
}

export async function getKpiReport(from: string, to: string, season: KpiSeason): Promise<KpiReport> {
  const { data } = await api.get<KpiReport>('/kpis', { params: { from, to, season } })
  return data
}
