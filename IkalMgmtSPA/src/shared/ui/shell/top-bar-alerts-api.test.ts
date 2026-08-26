import { apiRequest } from "@shared/api/client/request";
import {
  adaptTopBarAlertSummary,
  adaptTopBarAlertItem,
  loadRecentTopBarAlerts,
  loadTopBarAlertSummary,
  resolveTopBarAlert,
} from "./top-bar-alerts-api";

vi.mock("@shared/api/client/request", () => ({ apiRequest: vi.fn() }));

describe("top-bar alert contract", () => {
  beforeEach(() => vi.mocked(apiRequest).mockReset());

  it("accepts only a server-generated non-negative aggregate", () => {
    expect(
      adaptTopBarAlertSummary({
        generatedAt: "2030-01-01T00:00:00Z",
        unresolvedSecurityAlerts: 4,
      }),
    ).toEqual({ count: 4, generatedAt: "2030-01-01T00:00:00Z" });

    expect(() =>
      adaptTopBarAlertSummary({
        generatedAt: "2030-01-01T00:00:00Z",
        unresolvedSecurityAlerts: -1,
      }),
    ).toThrow(/non-negative integer/u);
    expect(() =>
      adaptTopBarAlertSummary({
        generatedAt: "2030-01-01T00:00:00Z",
        unresolvedSecurityAlerts: 1.5,
      }),
    ).toThrow(/non-negative integer/u);
  });

  it("uses the company-wide dashboard aggregate and a bounded unresolved list", async () => {
    vi.mocked(apiRequest)
      .mockResolvedValueOnce({ data: { count: 3 } } as never)
      .mockResolvedValueOnce({ data: [] } as never);

    await loadTopBarAlertSummary("en");
    await loadRecentTopBarAlerts("en");

    expect(apiRequest).toHaveBeenNthCalledWith(
      1,
      expect.objectContaining({
        operationKey: "dashboard.alert-summary",
        path: "/api/v1/dashboard",
        retryMode: "safe-read",
      }),
    );
    const recentRequest = vi.mocked(apiRequest).mock.calls[1]?.[0];
    expect(recentRequest).toEqual(
      expect.objectContaining({
        operationKey: "audit.security-events.alerts",
        retryMode: "safe-read",
      }),
    );
    expect(recentRequest?.path).toBe("/api/v1/audit/security-events/alerts");
  });

  it("accepts canonical deterministic UUIDs returned by the backend", () => {
    expect(
      adaptTopBarAlertItem({
        id: "00000000-0000-0000-0000-000000000001",
        eventType: "AUTH_FAILURE",
        riskLevel: "HIGH",
        createdAt: "2030-01-01T00:00:00Z",
      }).id,
    ).toBe("00000000-0000-0000-0000-000000000001");
  });

  it("resolves an alert through the generated workflow endpoint", async () => {
    vi.mocked(apiRequest).mockResolvedValueOnce({ data: {} } as never);
    await resolveTopBarAlert(
      "en",
      "00000000-0000-4000-8000-000000000001",
      "Reviewed",
    );
    expect(apiRequest).toHaveBeenCalledWith(
      expect.objectContaining({
        operationKey: "audit.security-events.alerts.resolve",
        path: "/api/v1/audit/security-events/00000000-0000-4000-8000-000000000001/resolve",
        method: "POST",
        body: JSON.stringify({ reason: "Reviewed" }),
        retryMode: "none",
      }),
    );
  });
});
