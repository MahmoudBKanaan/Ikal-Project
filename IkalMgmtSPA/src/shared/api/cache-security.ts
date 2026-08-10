import { queryClient } from "./server-state";
import { isSensitiveDomain, type CacheDomain } from "./cache-policy";

export type CacheSecurityEvent =
  | "logout"
  | "account-disabled"
  | "permission-refresh"
  | "scope-change"
  | "route-exit";

export async function evictForSecurityEvent(
  event: CacheSecurityEvent,
): Promise<void> {
  await queryClient.cancelQueries();
  if (
    event === "logout" ||
    event === "scope-change" ||
    event === "permission-refresh" ||
    event === "route-exit"
  ) {
    queryClient.clear();
    return;
  }
  queryClient.removeQueries({
    predicate: (query) =>
      typeof query.queryKey[0] === "string" &&
      isSensitiveDomain(query.queryKey[0] as CacheDomain),
  });
  await queryClient.invalidateQueries({ refetchType: "active" });
}
