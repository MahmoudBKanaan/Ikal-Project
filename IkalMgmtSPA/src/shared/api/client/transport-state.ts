import type { ApiError, ApiMeta } from "@shared/api/contracts/api-response";

export type TransportFailureKind =
  | "unauthenticated"
  | "permission-denied"
  | "not-found-or-concealed"
  | "conflict"
  | "validation"
  | "rate-limited"
  | "server-error"
  | "offline"
  | "timeout"
  | "cancelled"
  | "contract-error";

export interface SafeSupportIds {
  readonly requestId?: string;
  readonly correlationId?: string;
}

export interface TransportFailureState {
  readonly kind: TransportFailureKind;
  readonly status: number | null;
  readonly retryAt: string | null;
  readonly apiError: ApiError | null;
  readonly meta: ApiMeta | null;
  readonly supportIds: SafeSupportIds;
}

export class HttpTransportError extends Error {
  override readonly name = "HttpTransportError";

  constructor(readonly state: TransportFailureState) {
    super(state.kind);
  }
}

export function statusToFailureKind(status: number): TransportFailureKind {
  switch (status) {
    case 401:
      return "unauthenticated";
    case 403:
      return "permission-denied";
    case 404:
      return "not-found-or-concealed";
    case 409:
      return "conflict";
    case 422:
      return "validation";
    case 429:
      return "rate-limited";
    default:
      return status >= 500 ? "server-error" : "contract-error";
  }
}
