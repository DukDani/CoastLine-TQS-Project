import type { Account, Role } from '../api/auth'

/**
 * What each role may do in the UI (US1.2). The backend enforces the same rules (401/403);
 * these only hide controls that would be refused anyway.
 */
export function canOperateFleet(account: Account | null): boolean {
  return account?.role === 'OPERATOR' || account?.role === 'ADMIN'
}

export function isAdmin(account: Account | null): boolean {
  return account?.role === 'ADMIN'
}

export function canViewKpis(account: Account | null): boolean {
  return account?.role === 'MUNICIPALITY_MANAGER' || account?.role === 'ADMIN'
}

/** US4.1: the season calendar and the zone caps, like the KPIs, belong to the municipality. */
export function canManageSeasonalRules(account: Account | null): boolean {
  return canViewKpis(account)
}

export function isTechnician(account: Account | null): boolean {
  return account?.role === 'TECHNICIAN'
}

export function homeForRole(account: Account | null): string {
  if (account?.role === 'TOURIST') return '/rides'
  if (account?.role === 'TECHNICIAN') return '/maintenance'
  if (account?.role === 'MUNICIPALITY_MANAGER') return '/kpis'
  return '/'
}

export function canAccessPath(account: Account | null, path: string): boolean {
  if (path === '/' || path === '/login' || path === '/signup') return true
  if (path.startsWith('/rides')) return account?.role === 'TOURIST'
  if (path.startsWith('/dashboard')) return account?.role === 'TOURIST'
  if (path.startsWith('/operations')) return canOperateFleet(account)
  if (path.startsWith('/maintenance')) return canOperateFleet(account) || isTechnician(account)
  if (path.startsWith('/accounts')) return isAdmin(account)
  if (path.startsWith('/kpis')) return canViewKpis(account)
  if (path.startsWith('/rules')) return canManageSeasonalRules(account)
  return false
}

/** Roles an admin can hand out; ADMIN itself never is (backend answers 400). */
export const assignableRoles: Role[] = ['TOURIST', 'OPERATOR', 'TECHNICIAN', 'MUNICIPALITY_MANAGER']

export const roleLabel: Record<Role, string> = {
  TOURIST: 'Tourist',
  OPERATOR: 'Operator',
  TECHNICIAN: 'Technician',
  MUNICIPALITY_MANAGER: 'Municipality manager',
  ADMIN: 'Admin',
}
