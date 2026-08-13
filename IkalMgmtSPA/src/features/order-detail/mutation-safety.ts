import type { QueryClient } from "@tanstack/react-query";
import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import { orderDetailQueryKey, type OrderDetailAction } from "./model";

export interface OrderActionConfirmation {
  readonly orderId: string;
  readonly action: OrderDetailAction;
  readonly reason: string | null;
}

export function requireOrderActionConfirmation(
  confirmation: OrderActionConfirmation,
  confirm: (value: OrderActionConfirmation) => boolean,
): boolean {
  if (
    confirmation.action === "CANCEL" &&
    (confirmation.reason === null || confirmation.reason.trim().length === 0)
  ) {
    return false;
  }
  return confirm(Object.freeze({ ...confirmation }));
}

export async function invalidateAfterOrderTransition(
  client: Pick<QueryClient, "invalidateQueries">,
  scope: CurrentScope,
  orderId: string,
): Promise<void> {
  const dimensions = [
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
  ] as const;
  for (const queryKey of [
    orderDetailQueryKey(scope, orderId),
    ["orders", "board", ...dimensions] as const,
    ["dashboard", ...dimensions] as const,
  ]) {
    await client.invalidateQueries({ queryKey, refetchType: "active" });
  }
}
