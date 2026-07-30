import type {
  SafeSupportIds,
  TransportFailureKind,
} from "@shared/api/client/transport-state";

export interface MonitoringMetadata {
  readonly environment: "local" | "dev" | "staging" | "production";
  readonly release: string;
}

export interface SafeMonitoringEvent {
  readonly type: "frontend-error";
  readonly environment: MonitoringMetadata["environment"];
  readonly release: string;
  readonly failureKind: TransportFailureKind | "render-error";
  readonly status: number | null;
  readonly requestId: string | null;
  readonly correlationId: string | null;
}

export interface ErrorMonitoringProvider {
  readonly capture: (event: SafeMonitoringEvent) => void;
}

export interface ErrorMonitoringOptions {
  readonly metadata: MonitoringMetadata;
  readonly privacyApproved: boolean;
  readonly provider: ErrorMonitoringProvider;
}

/**
 * Allowlist-only monitoring boundary. Raw errors, messages, stacks, payloads,
 * URLs, form values, headers, tokens and provider data cannot enter the event.
 */
export class PrivacySafeErrorMonitor {
  constructor(private readonly options: ErrorMonitoringOptions) {}

  capture(input: {
    readonly failureKind: SafeMonitoringEvent["failureKind"];
    readonly status?: number | null;
    readonly supportIds?: SafeSupportIds;
  }): void {
    if (!this.options.privacyApproved) return;
    this.options.provider.capture(
      Object.freeze({
        type: "frontend-error",
        environment: this.options.metadata.environment,
        release: this.options.metadata.release,
        failureKind: input.failureKind,
        status: input.status ?? null,
        requestId: input.supportIds?.requestId ?? null,
        correlationId: input.supportIds?.correlationId ?? null,
      }),
    );
  }
}
