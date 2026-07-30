import type {
  CurrentUserSession,
  SessionScope,
} from "@shared/auth/auth-contracts";

export interface AuthorizationRequirement {
  readonly permission?: string;
  readonly scope?: Pick<SessionScope, "type" | "resourceId">;
}

export function normalizePermissionSet(
  codes: readonly string[],
): ReadonlySet<string> {
  return new Set(codes.map((code) => code.trim()).filter(Boolean));
}

export function allows(
  session: CurrentUserSession | null,
  requirement: AuthorizationRequirement,
): boolean {
  if (session?.status !== "ACTIVE") return false;
  const permissions = normalizePermissionSet(session.effectivePermissions);
  if (
    requirement.permission !== undefined &&
    !permissions.has(requirement.permission)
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
