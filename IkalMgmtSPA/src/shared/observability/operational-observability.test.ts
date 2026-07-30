import { describe, expect, it, vi } from "vitest";

import {
  recordOperationalMetric,
  type OperationalMetric,
} from "./operational-metrics";
import { createSafeBreadcrumb } from "./safe-breadcrumbs";
import { FrontendSupportTrail } from "./support-trail";

const requestId = "00000000-0000-4000-8000-000000000001";
const correlationId = "10000000-0000-4000-8000-000000000001";

describe("operational metrics", () => {
  it.each([
    "auth.login.duration",
    "auth.session_refresh.duration",
    "api.request.duration",
    "file.upload.failure",
    "orders.board_refresh.duration",
    "route.render.duration",
  ] as const)("records the fixed %s metric", (name) => {
    const record = vi.fn();
    const metric: OperationalMetric = {
      name,
      value: name === "file.upload.failure" ? 1 : 125,
      unit: name === "file.upload.failure" ? "count" : "millisecond",
      outcome: name === "file.upload.failure" ? "failure" : "success",
      statusClass: "2xx",
      environment: "staging",
      release: "release-1",
    };
    recordOperationalMetric({ record }, metric);
    expect(record).toHaveBeenCalledWith(metric);
  });

  it("rejects invalid values", () => {
    expect(() => {
      recordOperationalMetric(
        { record: vi.fn() },
        {
          name: "api.request.duration",
          value: Number.NaN,
          unit: "millisecond",
          outcome: "failure",
          statusClass: "5xx",
          environment: "production",
          release: "release-1",
        },
      );
    }).toThrow("finite and non-negative");
  });
});

it("creates breadcrumbs with no arbitrary metadata channel", () => {
  const breadcrumb = createSafeBreadcrumb({
    name: "request.completed",
    outcome: "failure",
    supportIds: { requestId, correlationId },
  });
  expect(breadcrumb).toEqual({
    name: "request.completed",
    outcome: "failure",
    requestId,
    correlationId,
  });
  expect(JSON.stringify(breadcrumb)).not.toMatch(
    /password|otp|token|url|address|complaint|cv|employee|applicant/iu,
  );
});

describe("frontend support trail", () => {
  it("keeps only bounded, validated support linkage", () => {
    const trail = new FrontendSupportTrail(
      { environment: "staging", release: "release-1" },
      1,
    );
    trail.record({
      recordedAt: "2030-01-01T00:00:00Z",
      requestId,
    });
    trail.record({
      recordedAt: "2030-01-01T00:01:00Z",
      correlationId,
    });
    expect(trail.snapshot()).toEqual([
      {
        environment: "staging",
        release: "release-1",
        recordedAt: "2030-01-01T00:01:00Z",
        requestId: null,
        correlationId,
      },
    ]);
  });

  it("drops invalid IDs and clears on session cleanup", () => {
    const trail = new FrontendSupportTrail({
      environment: "production",
      release: "release-1",
    });
    trail.record({
      recordedAt: "2030-01-01T00:00:00Z",
      requestId: "employee-123",
    });
    expect(trail.snapshot()).toHaveLength(0);
    trail.record({ recordedAt: "2030-01-01T00:00:00Z", requestId });
    trail.clear();
    expect(trail.snapshot()).toHaveLength(0);
  });
});
