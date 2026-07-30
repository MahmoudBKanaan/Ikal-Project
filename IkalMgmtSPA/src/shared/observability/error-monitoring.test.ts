import { describe, expect, it, vi } from "vitest";

import { PrivacySafeErrorMonitor } from "./error-monitoring";

describe("privacy-safe error monitoring", () => {
  it("fails closed until privacy approval", () => {
    const capture = vi.fn();
    const monitor = new PrivacySafeErrorMonitor({
      metadata: { environment: "production", release: "1.2.3" },
      privacyApproved: false,
      provider: { capture },
    });
    monitor.capture({ failureKind: "render-error" });
    expect(capture).not.toHaveBeenCalled();
  });

  it("sends only allowlisted metadata and safe identifiers", () => {
    const capture = vi.fn();
    const monitor = new PrivacySafeErrorMonitor({
      metadata: { environment: "staging", release: "1.2.3" },
      privacyApproved: true,
      provider: { capture },
    });
    monitor.capture({
      failureKind: "server-error",
      status: 503,
      supportIds: {
        requestId: "00000000-0000-4000-8000-000000000001",
      },
    });
    expect(capture).toHaveBeenCalledWith({
      type: "frontend-error",
      environment: "staging",
      release: "1.2.3",
      failureKind: "server-error",
      status: 503,
      requestId: "00000000-0000-4000-8000-000000000001",
      correlationId: null,
    });
    expect(JSON.stringify(capture.mock.calls)).not.toMatch(
      /message|stack|payload|token|url|header/iu,
    );
  });
});
