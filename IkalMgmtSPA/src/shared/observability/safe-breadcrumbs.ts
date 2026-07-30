import type { SafeSupportIds } from "@shared/api/client/transport-state";

export type SafeBreadcrumbName =
  | "route.started"
  | "route.completed"
  | "request.started"
  | "request.completed"
  | "session.refresh"
  | "upload.failed";

export interface SafeBreadcrumb {
  readonly name: SafeBreadcrumbName;
  readonly outcome: "success" | "failure" | "cancelled" | null;
  readonly requestId: string | null;
  readonly correlationId: string | null;
}

/**
 * Fixed allowlist only. There is intentionally no general metadata, message,
 * payload, URL, identifier or free-text field.
 */
export function createSafeBreadcrumb(input: {
  readonly name: SafeBreadcrumbName;
  readonly outcome?: SafeBreadcrumb["outcome"];
  readonly supportIds?: SafeSupportIds;
}): SafeBreadcrumb {
  return Object.freeze({
    name: input.name,
    outcome: input.outcome ?? null,
    requestId: input.supportIds?.requestId ?? null,
    correlationId: input.supportIds?.correlationId ?? null,
  });
}
