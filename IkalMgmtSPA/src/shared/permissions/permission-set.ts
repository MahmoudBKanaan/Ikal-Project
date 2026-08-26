import type {
  CurrentUserSession,
  SessionScope,
} from "@shared/auth/auth-contracts";

import {
  isPermissionCode,
  knownPermissionCodes,
  type PermissionCode,
} from "./permission-catalogue";

export interface AuthorizationRequirement {
  readonly permission?: PermissionCode;
  readonly scope?: Pick<SessionScope, "type" | "resourceId">;
}

export function normalizePermissionSet(
  codes: readonly string[],
): ReadonlySet<PermissionCode> {
  return new Set(knownPermissionCodes(codes));
}

export function allows(
  session: CurrentUserSession | null,
  requirement: AuthorizationRequirement,
): boolean {
  if (session?.status !== "ACTIVE") return false;
  if (
    requirement.permission !== undefined &&
    (!isPermissionCode(requirement.permission) ||
      !normalizePermissionSet(session.effectivePermissions).has(
        requirement.permission,
      ))
  ) {
    return false;
  }
  return (
    requirement.scope === undefined ||
    session.resolvedScopes.some(
      (scope) =>
        scope.type === requirement.scope?.type &&
        scope.resourceId === requirement.scope.resourceId,
    )
  );
}

export function sessionHasPermission(
  session: CurrentUserSession | null,
  code: PermissionCode,
): boolean {
  return allows(session, { permission: code });
}
