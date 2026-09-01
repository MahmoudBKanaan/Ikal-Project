import { fireEvent, render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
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
  adaptReportResult,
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
    expect(Object.keys(reportsOperations)).toEqual([
      "definitions",
      "run",
      "export",
      "exportStatus",
    ]);
    expect(reportsPermissions).toEqual({
      read: "analytics.read",
      export: "analytics.export",
    });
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

  it("adapts and renders complete cards, charts, tables, and safe drill-downs", () => {
    const definitions = adaptReportDefinitions([
      {
        code: "ORDERS",
        nameEn: "Orders report",
        nameAr: "تقرير الطلبات",
        category: "OPERATIONS",
        requiredPermission: "analytics.read",
        acceptedScopeTypes: ["BRAND", "OUTLET"],
        parameters: [
          {
            key: "dateFrom",
            type: "DATE",
            required: true,
            labelEn: "From",
            labelAr: "من",
          },
          {
            key: "dateTo",
            type: "DATE",
            required: true,
            labelEn: "To",
            labelAr: "إلى",
          },
          {
            key: "outletId",
            type: "SCOPE_SELECTOR",
            required: false,
            labelEn: "Outlet",
            labelAr: "الفرع",
          },
        ],
        presentations: ["CARDS", "CHART", "TABLE"],
        drillDownPath: "/orders",
        maximumExportRows: 500,
      },
    ]);
    const result = adaptReportResult({
      code: "ORDERS",
      category: "OPERATIONS",
      generatedAt: "2026-09-01T00:00:00Z",
      cards: [
        {
          key: "sales",
          labelEn: "Sales",
          labelAr: "المبيعات",
          value: "125.50",
          valueType: "MONEY",
          currency: "SAR",
        },
        {
          key: "orders",
          labelEn: "Orders",
          labelAr: "الطلبات",
          value: "3",
          valueType: "INTEGER",
          currency: null,
        },
      ],
      series: [
        {
          key: "daily",
          labelEn: "Daily sales",
          labelAr: "المبيعات اليومية",
          points: [{ label: "2026-09-01", value: "125.50" }],
        },
      ],
      table: {
        columns: ["day", "orders"],
        rows: [{ day: "2026-09-01", orders: "3" }],
        totalRows: 1,
        truncated: true,
      },
      drillDowns: [
        {
          labelEn: "Open orders",
          labelAr: "فتح الطلبات",
          path: "/orders?source=report",
        },
      ],
    });
    const onRun = vi.fn();
    const onExport = vi.fn();
    const { rerender } = render(
      <MemoryRouter>
        <ReportsPage
          locale="en"
          scope={scope}
          state={{ kind: "success", definitions, result }}
          onRun={onRun}
          onExport={onExport}
        />
      </MemoryRouter>,
    );
    fireEvent.change(screen.getByLabelText("From"), {
      target: { value: "2026-08-01" },
    });
    fireEvent.change(screen.getByLabelText("To"), {
      target: { value: "2026-08-31" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Run" }));
    fireEvent.click(screen.getByRole("button", { name: "Export aggregates" }));
    expect(onRun).toHaveBeenCalledWith("ORDERS", {
      dateFrom: "2026-08-01",
      dateTo: "2026-08-31",
    });
    expect(onExport).toHaveBeenCalledWith("ORDERS", {
      dateFrom: "2026-08-01",
      dateTo: "2026-08-31",
    });
    expect(screen.getByRole("meter")).toHaveValue(125.5);
    expect(screen.getByRole("status")).toHaveTextContent("Result was bounded");
    expect(screen.getByRole("link", { name: "Open orders" })).toHaveAttribute(
      "href",
      "/orders?source=report",
    );

    rerender(
      <MemoryRouter>
        <ReportsPage
          locale="ar"
          scope={scope}
          state={{ kind: "success", definitions, result }}
          onRun={onRun}
          onExport={onExport}
        />
      </MemoryRouter>,
    );
    expect(
      screen.getByRole("heading", { name: "نتيجة التقرير" }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole("link", { name: "فتح الطلبات" }),
    ).toBeInTheDocument();
  });

  it("fails closed for malformed report contracts", () => {
    expect(() => adaptReportDefinitions({})).toThrow(
      "Invalid report definitions",
    );
    expect(() =>
      adaptReportDefinitions([
        {
          code: "X",
          nameEn: "X",
          nameAr: "س",
          category: "X",
          requiredPermission: "x",
          acceptedScopeTypes: [],
          parameters: [],
          presentations: ["MAP"],
          drillDownPath: "/x",
          maximumExportRows: 1,
        },
      ]),
    ).toThrow("Invalid presentation");
    expect(() =>
      adaptReportResult({
        code: "X",
        category: "X",
        generatedAt: "now",
        cards: [],
        series: [],
        table: { columns: [], rows: [], totalRows: -1, truncated: false },
        drillDowns: [],
      }),
    ).toThrow("Invalid integer");
    expect(() =>
      adaptReportResult({
        code: "X",
        category: "X",
        generatedAt: "now",
        cards: [],
        series: [],
        table: { columns: [], rows: [], totalRows: 0, truncated: false },
        drillDowns: [
          { labelEn: "Unsafe", labelAr: "غير آمن", path: "//evil.test" },
        ],
      }),
    ).toThrow("Unsafe drill-down path");
  });
});
