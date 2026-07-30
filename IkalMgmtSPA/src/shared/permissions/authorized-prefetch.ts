import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { allows, type AuthorizationRequirement } from "./permission-set";
export async function authorizedPrefetch(
  session: CurrentUserSession | null,
  requirement: AuthorizationRequirement,
  prefetch: () => Promise<void>,
): Promise<boolean> {
  if (!allows(session, requirement)) return false;
  await prefetch();
  return true;
}
