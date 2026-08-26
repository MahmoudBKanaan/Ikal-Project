import type { SafeSupportIds } from "./transport-state";

const supportIdPattern =
  /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu;

export interface SafeSupportReference {
  readonly requestId: string | null;
  readonly correlationId: string | null;
}

export function createSafeSupportReference(
  ids: SafeSupportIds,
): SafeSupportReference | null {
  const requestId = safeSupportId(ids.requestId);
  const correlationId = safeSupportId(ids.correlationId);
  if (requestId === null && correlationId === null) return null;
  return Object.freeze({
    requestId,
    correlationId,
  });
}

export function safeSupportId(value: string | null | undefined): string | null {
  return typeof value === "string" && supportIdPattern.test(value)
    ? value.toLowerCase()
    : null;
}

export function supportIdsFromResponse(
  response: Response,
  envelopeRequestId?: string,
): SafeSupportIds {
  const requestId =
    safeSupportId(response.headers.get("X-Request-Id")) ??
    safeSupportId(envelopeRequestId);
  const correlationId = safeSupportId(response.headers.get("X-Correlation-Id"));
  return Object.freeze({
    ...(requestId === null ? {} : { requestId }),
    ...(correlationId === null ? {} : { correlationId }),
  });
}
