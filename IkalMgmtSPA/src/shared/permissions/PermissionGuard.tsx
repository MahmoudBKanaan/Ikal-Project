import type { ReactNode } from "react";

import type { CurrentUserSession } from "@shared/auth/auth-contracts";

import { allows, type AuthorizationRequirement } from "./permission-set";

export function PermissionGuard({
  session,
  requirement,
  fallback = null,
  children,
}: {
  readonly session: CurrentUserSession | null;
  readonly requirement: AuthorizationRequirement;
  readonly fallback?: ReactNode;
  readonly children: ReactNode;
}) {
  return allows(session, requirement) ? children : fallback;
}
