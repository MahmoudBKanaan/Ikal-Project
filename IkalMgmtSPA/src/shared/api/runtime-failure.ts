import { HttpTransportError } from "@shared/api/client/transport-state";

export type RuntimeFailureKind =
  | "permission-limited"
  | "rate-limited"
  | "offline"
  | "not-found"
  | "validation"
  | "conflict"
  | "integration-error";

export function runtimeFailureKind(error: unknown): RuntimeFailureKind {
  if (!(error instanceof HttpTransportError)) return "integration-error";
  const kind = error.state.kind;
  if (kind === "unauthenticated") {
    if (typeof window !== "undefined") {
      window.dispatchEvent(new Event("ikal:session-expired"));
    }
    return "permission-limited";
  }
  if (kind === "permission-denied") return "permission-limited";
  if (kind === "rate-limited") return "rate-limited";
  if (kind === "offline" || kind === "timeout") return "offline";
  if (kind === "not-found-or-concealed") return "not-found";
  if (kind === "validation") return "validation";
  if (kind === "conflict") return "conflict";
  // 5xx and malformed/unsupported envelopes fail safely as an integration
  // error. Cancelled requests are ignored by the resource hook's abort guard.
  return "integration-error";
}
