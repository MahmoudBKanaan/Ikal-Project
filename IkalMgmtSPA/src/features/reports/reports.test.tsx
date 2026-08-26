import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { ReportsPage } from "./ReportsPage";
import {
  reportsAccess,
  reportsDisplayPolicy,
  reportsOperations,
  reportsPermissions,
  reportsPrivacyPolicy,
  reportsQueryKey,
  reportsScopePolicy,
  adaptReportDefinitions,
} from "./model";

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

describe("Reports foundation", () => {
  it("uses generated operations and canonical permissions", () => {
    expect(Object.keys(reportsOperations)).toEqual(["definitions", "run", "export", "exportStatus"]);
    expect(reportsPermissions).toEqual({ read: "analytics.read", export: "analytics.export" });
    expect(reportsAccess(new Set(["invented.report.read"]))).toEqual({
      mayRead: false,
      mayExport: false,
    });
    expect(adaptReportDefinitions([])).toEqual([]);
  });

  it("keys reads by all five scopes and date range", () => {
    expect(
      reportsQueryKey(scope, {
        reportCode: "orders",
        dateFrom: "2026-07-01",
        dateTo: "2026-07-30",
      }),
    ).toEqual([
      "reports",
      "hub",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
      "orders",
      "2026-07-01",
      "2026-07-30",
    ]);
    expect(reportsScopePolicy).toMatchObject({
      cacheIncludesAllFiveScopes: true,
      cancelInFlightOnChange: true,
      clearQueriesOnChange: true,
      persistentCache: false,
    });
  });

  it.each([
    ["loading", "Loading reports"],
    ["empty", "No reports"],
    ["filtered-empty", "No matching reports"],
    ["permission-limited", "Access is unavailable"],
    ["not-found", "Page unavailable"],
    ["validation", "The filters could not be validated"],
    ["conflict", "The server data has changed"],
    ["stale-version", "The displayed data is stale"],
    ["rate-limited", "Too many requests"],
    ["integration-error", "The reports service is unavailable"],
    ["offline", "You are offline"],
    ["disabled", "Reports are disabled"],
    ["submitting", "Submitting request"],
  ] as const)("renders the %s state", (kind, text) => {
    render(<ReportsPage locale="en" scope={scope} state={{ kind }} />);
    expect(screen.getByText(text)).toBeInTheDocument();
  });

  it("renders structurally empty success in English and Arabic", () => {
    const { rerender } = render(
      <ReportsPage
        locale="en"
        scope={scope}
        state={{ kind: "success", definitions: [], result: null }}
      />,
    );
    expect(
      screen.getByRole("heading", { name: "Reports" }),
    ).toBeInTheDocument();
    expect(screen.queryByText(/\d+\s*SAR/iu)).toBeNull();
    rerender(
      <ReportsPage
        locale="ar"
        scope={scope}
        state={{ kind: "success", definitions: [], result: null }}
      />,
    );
    expect(
      screen.getByRole("heading", { name: "التقارير" }),
    ).toBeInTheDocument();
  });

  it("declares display, money, and privacy policies", () => {
    expect(reportsDisplayPolicy).toMatchObject({
      equivalentFieldsAndActions: true,
      hoverOnlyBehavior: false,
      identifiers: "bdi",
      timeZone: "Asia/Riyadh",
      currency: "backend-code-and-exact-value-only",
      clientFinancialCalculations: false,
    });
    expect(reportsPrivacyPolicy).toMatchObject({
      sensitiveFilterValuesInUrl: false,
      persistentStorage: false,
      persistentQueryCache: false,
      logs: false,
      analytics: false,
      screenshotsContainRealReportData: false,
      fixturesContainRealReportData: false,
      signedUrlsPersisted: false,
    });
  });
});
