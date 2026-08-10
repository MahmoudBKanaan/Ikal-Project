import type { QueryClient } from "@tanstack/react-query";

export async function reconcileAfterScopeAssignment(
  client: Pick<QueryClient, "invalidateQueries">,
  refreshCurrentSession: () => Promise<void>,
): Promise<"all-scoped-caches-invalidated-session-refreshed"> {
  await client.invalidateQueries({ refetchType: "active" });
  await refreshCurrentSession();
  return "all-scoped-caches-invalidated-session-refreshed";
}
