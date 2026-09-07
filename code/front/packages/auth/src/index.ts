import type { AuthSessionResponse, PermissionCode, RoleCode } from '@space-fit/contracts';

export function hasRole(session: AuthSessionResponse | null, role: RoleCode): boolean {
  return session?.authenticated === true && session.roles.includes(role);
}

export function hasAnyRole(
  session: AuthSessionResponse | null,
  roles: readonly RoleCode[],
): boolean {
  return roles.some((role) => hasRole(session, role));
}

export function hasPermission(
  session: AuthSessionResponse | null,
  permission: PermissionCode,
): boolean {
  return session?.authenticated === true && session.permissions.includes(permission);
}

export function hasEveryPermission(
  session: AuthSessionResponse | null,
  permissions: readonly PermissionCode[],
): boolean {
  return permissions.every((permission) => hasPermission(session, permission));
}
