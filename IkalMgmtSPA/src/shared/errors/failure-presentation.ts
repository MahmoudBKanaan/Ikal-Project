import type {
  TransportFailureKind,
  TransportFailureState,
} from "@shared/api/client/transport-state";

export interface FailurePresentation {
  readonly title: string;
  readonly message: string;
  readonly retryAllowed: boolean;
  readonly silent: boolean;
}

const presentations: Readonly<
  Record<TransportFailureKind, FailurePresentation>
> = {
  unauthenticated: {
    title: "Session expired",
    message: "Sign in again to continue.",
    retryAllowed: false,
    silent: false,
  },
  "permission-denied": {
    title: "Unavailable",
    message: "You do not have access to this action.",
    retryAllowed: false,
    silent: false,
  },
  "not-found-or-concealed": {
    title: "Unavailable",
    message: "This resource is unavailable or no longer exists.",
    retryAllowed: false,
    silent: false,
  },
  conflict: {
    title: "Newer data is available",
    message: "Review the latest data before applying your changes again.",
    retryAllowed: false,
    silent: false,
  },
  validation: {
    title: "Check the highlighted fields",
    message: "Some information needs correction.",
    retryAllowed: false,
    silent: false,
  },
  "rate-limited": {
    title: "Too many requests",
    message: "Wait until the indicated time before trying again.",
    retryAllowed: false,
    silent: false,
  },
  "server-error": {
    title: "Service unavailable",
    message: "The service could not complete the request.",
    retryAllowed: true,
    silent: false,
  },
  offline: {
    title: "You are offline",
    message: "Reconnect before continuing.",
    retryAllowed: true,
    silent: false,
  },
  timeout: {
    title: "Request timed out",
    message: "The request did not finish in time.",
    retryAllowed: true,
    silent: false,
  },
  cancelled: { title: "", message: "", retryAllowed: false, silent: true },
  "contract-error": {
    title: "Something went wrong",
    message: "The response could not be processed safely.",
    retryAllowed: false,
    silent: false,
  },
};

export function getFailurePresentation(
  state: TransportFailureState,
): FailurePresentation {
  return presentations[state.kind];
}
