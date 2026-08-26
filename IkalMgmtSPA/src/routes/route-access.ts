import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { backendScopeTypeByKind } from "@shared/scope/current-scope";

import { routeRegistry, type RouteMetadata } from "./route-registry";

export function routeIsPermitted(
  route: RouteMetadata,
  session: CurrentUserSession,
  capabilities: Readonly<Record<string, boolean>>,
): boolean {
  if (session.status !== "ACTIVE") return false;
  if (route.capability !== null && capabilities[route.capability] !== true)
    return false;
  if (route.anyPermission.length === 0) return true;
  const permissions = new Set(session.effectivePermissions);
  return route.anyPermission.some((permission) => permissions.has(permission));
}

export function routeAcceptsCurrentScope(
  route: RouteMetadata,
  currentScope: CurrentScope,
): boolean {
  const selectedTypes = Object.entries(backendScopeTypeByKind)
    .filter(([kind]) => currentScope[kind as keyof CurrentScope] != null)
    .map(([, type]) => type);
  return (
    selectedTypes.length === 0 ||
    selectedTypes.every((type) => route.scopes.includes(type))
  );
}

export function firstPermittedRoute(
  capabilities: Readonly<Record<string, boolean>>,
  session: CurrentUserSession,
  currentScope?: CurrentScope,
): string {
  return (
    routeRegistry.find(
      (route) =>
        route.authentication === "authenticated" &&
        route.id !== "foundation" &&
        !route.path.includes(":") &&
        routeIsPermitted(route, session, capabilities) &&
        (currentScope === undefined ||
          routeAcceptsCurrentScope(route, currentScope)),
    )?.path ?? "/"
  );
}
