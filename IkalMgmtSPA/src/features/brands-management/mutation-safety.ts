import type { QueryClient } from "@tanstack/react-query";
import type { CurrentScope } from "@shared/scope/current-scope";
import { brandsManagementQueryKey } from "./model";

export type BrandLifecycleAction = "activate" | "deactivate";
export interface BrandLifecycleConfirmation {
  readonly brandId: string;
  readonly targetScopeBrandId: string | null;
  readonly action: BrandLifecycleAction;
  readonly reason: string | null;
}

export function requireBrandLifecycleConfirmation(
  value: BrandLifecycleConfirmation,
  confirm: (value: BrandLifecycleConfirmation) => boolean,
): boolean {
  if (
    value.action === "deactivate" &&
    (value.reason === null || value.reason.trim() === "")
  ) {
    return false;
  }
  if (
    value.targetScopeBrandId !== null &&
    value.targetScopeBrandId !== value.brandId
  ) {
    return false;
  }
  return confirm(
    Object.freeze({
      ...value,
      reason: value.reason?.trim() ?? null,
    }),
  );
}

export const brandValidationPolicy = Object.freeze({
  uniqueCodeAuthority: "backend-409-or-422",
  relationshipAuthority: "backend-409-or-422",
  optimisticConflict: "reload-latest-and-reapply-explicitly",
  automaticMutationRetry: false,
});

export async function invalidateAfterBrandMutation(
  client: Pick<QueryClient, "invalidateQueries">,
  scope: CurrentScope,
): Promise<void> {
  const dimensions = brandsManagementQueryKey(scope).slice(2);
  for (const queryKey of [
    brandsManagementQueryKey(scope),
    ["brands", "selector", ...dimensions],
    ["scope", "outlets", ...dimensions],
    ["scope", "kitchens", ...dimensions],
    ["menus", ...dimensions],
    ["content", ...dimensions],
  ]) {
    await client.invalidateQueries({ queryKey, refetchType: "active" });
  }
}
