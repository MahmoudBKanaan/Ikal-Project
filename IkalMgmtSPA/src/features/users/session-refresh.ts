import type { QueryClient } from "@tanstack/react-query";
import type { CurrentScope } from "@shared/scope/current-scope";
import { usersQueryKey } from "./model";

export interface UserAccessChangeContext {
  readonly currentUserId: string;
  readonly affectedUserId: string;
  readonly refreshCurrentSession: () => Promise<void>;
}

export type UserAccessRefreshResult =
  "current-session-refreshed" | "affected-session-revocation-required";

export async function reconcileAfterUserAccessChange(
  client: Pick<QueryClient, "invalidateQueries">,
  scope: CurrentScope,
  context: UserAccessChangeContext,
): Promise<UserAccessRefreshResult> {
  const dimensions = usersQueryKey(scope).slice(2);
  for (const queryKey of [
    usersQueryKey(scope),
    ["security", "roles", ...dimensions],
    ["security", "scopes", ...dimensions],
  ]) {
    await client.invalidateQueries({ queryKey, refetchType: "active" });
  }
  if (context.affectedUserId === context.currentUserId) {
    await context.refreshCurrentSession();
    return "current-session-refreshed";
  }
  return "affected-session-revocation-required";
}
