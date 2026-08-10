import { createSafeSupportReference } from "@shared/api/client/support-reference";
import { HttpTransportError } from "@shared/api/client/transport-state";

export interface OrderTransitionFailure {
  readonly kind: "conflict" | "rejected";
  readonly latestStateReloaded: boolean;
  readonly requiresExplicitRetry: true;
  readonly requestId: string | null;
  readonly correlationId: string | null;
}

export async function resolveOrderTransitionFailure(
  error: unknown,
  reloadLatest: () => Promise<void>,
): Promise<OrderTransitionFailure> {
  const transportError = error instanceof HttpTransportError ? error : null;
  const conflict = transportError?.state.kind === "conflict";
  if (conflict) await reloadLatest();
  const support = createSafeSupportReference(
    transportError?.state.supportIds ?? {},
  );
  return Object.freeze({
    kind: conflict ? "conflict" : "rejected",
    latestStateReloaded: conflict,
    requiresExplicitRetry: true,
    requestId: support?.requestId ?? null,
    correlationId: support?.correlationId ?? null,
  });
}
