import type { SafeSupportIds } from "./transport-state";

export interface SafeSupportReference {
  readonly requestId: string | null;
  readonly correlationId: string | null;
}

export function createSafeSupportReference(
  ids: SafeSupportIds,
): SafeSupportReference | null {
  if (ids.requestId === undefined && ids.correlationId === undefined)
    return null;
  return Object.freeze({
    requestId: ids.requestId ?? null,
    correlationId: ids.correlationId ?? null,
  });
}
