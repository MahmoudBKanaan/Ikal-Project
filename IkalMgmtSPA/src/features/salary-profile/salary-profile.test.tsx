import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { SalaryProfilePage } from "./SalaryProfilePage";
import {
  inactiveSalaryProfile,
  mayAccessSalaryProfile,
  salaryProfileContract,
  salaryProfileActivationGate,
  salaryProfileDisplayPolicy,
  salaryProfileFixturePolicy,
  salaryProfilePermissionContract,
  salaryProfilePrivacyPolicy,
  salaryProfileQueryKey,
  salaryProfileRequiredDecisions,
  salaryProfileScopePolicy,
} from "./model";

const id = "00000000-0000-4000-8000-000000000001";
const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

describe("Salary Profile quarantine", () => {
  it("defines no fake DTO, API, permission, data, or access", () => {
    expect(salaryProfileContract).toBeNull();
    expect(salaryProfilePermissionContract).toBeNull();
    expect(inactiveSalaryProfile()).toEqual({
      fields: [],
      contractStatus: "inactive",
    });
    expect(mayAccessSalaryProfile(new Set(["payroll.admin"]))).toBe(false);
  });

  it("keys by every scope and employee while prohibiting persistence", () => {
    expect(salaryProfileQueryKey(scope, id)).toEqual([
      "payroll",
      "salary-profile",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
      id,
    ]);
    expect(salaryProfileScopePolicy).toMatchObject({
      cancelInFlightOnChange: true,
      clearOnScopeChange: true,
      closeSensitiveViewOnChange: true,
      persistentCache: false,
    });
    expect(salaryProfilePrivacyPolicy.persist).toBe(false);
    expect(salaryProfilePrivacyPolicy).toMatchObject({
      persistentQueryCache: false,
      logPayloads: false,
      analyticsPayloads: false,
      screenshotsContainSalaryData: false,
      fixturesContainSalaryData: false,
    });
  });

  it("declares bilingual, Riyadh, and server-authoritative money rules", () => {
    expect(salaryProfileDisplayPolicy).toEqual({
      localeSource: "application-and-backend-meta",
      directionSource: "application-and-backend-meta",
      identifiers: "bidi-isolated",
      instantTimezone: "Asia/Riyadh",
      instantSource: "backend-only-not-applicable",
      moneySource: "backend-exact-decimal-only-not-applicable",
      currencySource: "backend-code-only-not-applicable",
      clientFinancialCalculations: false,
    });
  });

  it("stays hidden and non-functional until every activation gate is approved", () => {
    expect(salaryProfileActivationGate).toEqual({
      hiddenWithoutApprovedModule: true,
      hiddenWithoutApprovedPermissions: true,
      hiddenWithoutApprovedScope: true,
      hiddenWithoutSecurityReview: true,
      navigationEntry: false,
      prefetch: false,
      apiActivity: false,
      fakeFunctionalScreen: false,
      dependency: "IFM-BE-031",
    });
    expect(salaryProfileRequiredDecisions).toEqual([
      "base-salary",
      "allowances",
      "deductions",
      "payment-details",
      "effective-dates",
      "approval-workflow",
      "masking",
      "dual-control",
      "audit",
      "retention",
    ]);
  });

  it("prohibits real salary and bank data from every evidence channel", () => {
    expect(salaryProfileFixturePolicy).toEqual({
      realBankDetails: false,
      realIbans: false,
      realAccountNumbers: false,
      salaryValues: false,
      productionScreenshots: false,
      analyticsPayloads: false,
      tests: "structural-empty-or-obviously-synthetic-only",
    });
    expect(JSON.stringify(inactiveSalaryProfile())).not.toMatch(
      /iban|bank|account|salary|amount/iu,
    );
  });

  it("renders equivalent English and Arabic post-MVP boundaries", () => {
    const { rerender } = render(
      <SalaryProfilePage employeeId={id} locale="en" scope={scope} />,
    );
    expect(
      screen.getByRole("heading", { name: "Salary Profile" }),
    ).toBeVisible();
    expect(screen.getByText(id)).toHaveAttribute("dir", "auto");
    expect(screen.getByRole("status")).toHaveTextContent(
      "Salary Profile is deferred until after MVP",
    );
    rerender(<SalaryProfilePage employeeId={id} locale="ar" scope={scope} />);
    expect(screen.getByRole("heading", { name: "ملف الراتب" })).toBeVisible();
    expect(screen.getByRole("status")).toHaveTextContent(
      "ملف الراتب مؤجل لما بعد الإطلاق الأولي",
    );
  });

  it.each([
    ["loading", "Checking the contract", "status", "true"],
    ["empty", "No salary data", "status", null],
    ["filtered-empty", "No matching salary data", "status", null],
    ["disabled", "The module is disabled", "status", null],
    ["permission-limited", "Access is unavailable", "status", null],
    ["not-found", "Page unavailable", "alert", null],
    ["validation", "The request could not be validated", "alert", null],
    ["conflict", "The server data has changed", "alert", null],
    ["stale-version", "The displayed data is stale", "alert", null],
    ["rate-limited", "Too many requests", "alert", null],
    ["integration-error", "The service is unavailable", "alert", null],
    ["offline", "You are offline", "alert", null],
    ["submitting", "Submitting request", "status", "true"],
    [
      "contract-unavailable",
      "Salary Profile is deferred until after MVP",
      "status",
      null,
    ],
    ["success", "The module is not activated", "status", null],
  ] as const)("renders %s safely", (kind, label, role, busy) => {
    render(
      <SalaryProfilePage
        employeeId={id}
        locale="en"
        scope={scope}
        state={
          kind === "success"
            ? { kind, data: inactiveSalaryProfile() }
            : { kind }
        }
      />,
    );
    const region = screen.getByRole(role);
    expect(region).toHaveTextContent(label);
    if (busy) expect(region).toHaveAttribute("aria-busy", busy);
  });
});
