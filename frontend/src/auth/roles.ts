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

/** Roles an admin can hand out; ADMIN itself never is (backend answers 400). */
export const assignableRoles: Role[] = ['TOURIST', 'OPERATOR', 'TECHNICIAN', 'MUNICIPALITY_MANAGER']

export const roleLabel: Record<Role, string> = {
  TOURIST: 'Tourist',
  OPERATOR: 'Operator',
  TECHNICIAN: 'Technician',
  MUNICIPALITY_MANAGER: 'Municipality manager',
  ADMIN: 'Admin',
}
