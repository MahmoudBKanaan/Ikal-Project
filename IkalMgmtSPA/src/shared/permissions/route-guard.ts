import type { CurrentUserSession } from "@shared/auth/auth-contracts";

import { allows, type AuthorizationRequirement } from "./permission-set";

export type RouteGuardResult = "allow" | "login" | "forbidden";

export function guardRoute(
  session: CurrentUserSession | null,
  requirement: AuthorizationRequirement,
): RouteGuardResult {
  if (session === null) return "login";
  return allows(session, requirement) ? "allow" : "forbidden";
}
