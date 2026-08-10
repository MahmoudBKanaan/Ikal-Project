import type { QueryClient } from "@tanstack/react-query";
import type { CurrentScope } from "@shared/scope/current-scope";
import { permissionsQueryKey, rolesQueryKey } from "./model";

export async function reconcileAfterRoleChange(
  client: Pick<QueryClient, "invalidateQueries">,
  scope: CurrentScope,
  refreshCurrentSession: () => Promise<void>,
): Promise<"current-session-refreshed-impact-unknown"> {
  const dimensions = rolesQueryKey(scope).slice(2);
  for (const queryKey of [
    rolesQueryKey(scope),
    permissionsQueryKey(scope),
    ["security", "users", ...dimensions],
  ]) {
    await client.invalidateQueries({ queryKey, refetchType: "active" });
  }
  await refreshCurrentSession();
  return "current-session-refreshed-impact-unknown";
}
