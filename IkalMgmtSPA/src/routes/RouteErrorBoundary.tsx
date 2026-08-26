import { isRouteErrorResponse, useRouteError } from "react-router-dom";
import { HttpTransportError } from "@shared/api/client/transport-state";
import { SupportReferences } from "@shared/errors/SupportReferences";

export function RouteErrorBoundary() {
  const error = useRouteError();
  if (error instanceof HttpTransportError) {
    return (
      <RouteFailure
        kind={routeFailureFromTransport(error)}
        supportIds={error.state.supportIds}
      />
    );
  }
  if (isRouteErrorResponse(error)) {
    if (error.status === 404) return <RouteFailure kind="not-found" />;
    if (error.status === 401) return <RouteFailure kind="session-expired" />;
    if (error.status === 403) return <RouteFailure kind="permission" />;
    if ([502, 503, 504].includes(error.status))
      return <RouteFailure kind="provider" />;
  }
  return <RouteFailure kind="unexpected" />;
}

export function RouteFailure({
  kind,
  supportIds = {},
}: {
  readonly kind:
    "not-found" | "permission" | "provider" | "session-expired" | "unexpected";
  readonly supportIds?: {
    readonly requestId?: string;
    readonly correlationId?: string;
  };
}) {
  const content = {
    "not-found": [
      "Page not found",
      "The requested resource could not be found.",
    ],
    permission: ["Access denied", "You do not have access to this page."],
    provider: [
      "Provider unavailable",
      "The connected provider is temporarily unavailable.",
    ],
    "session-expired": ["Session expired", "Sign in again to continue."],
    unexpected: ["Page unavailable", "Reload the page to try again."],
  } as const;
  return (
    <main aria-live="assertive" className="app-shell" role="alert">
      <h1>{content[kind][0]}</h1>
      <p>{content[kind][1]}</p>
      <SupportReferences ids={supportIds} />
    </main>
  );
}

function routeFailureFromTransport(error: HttpTransportError) {
  switch (error.state.kind) {
    case "unauthenticated":
      return "session-expired" as const;
    case "permission-denied":
      return "permission" as const;
    case "not-found-or-concealed":
      return "not-found" as const;
    case "offline":
    case "timeout":
    case "server-error":
    case "rate-limited":
      return "provider" as const;
    case "conflict":
    case "validation":
    case "cancelled":
    case "contract-error":
      return "unexpected" as const;
  }
}
