import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { HireWorkflowPage } from "./HireWorkflowPage";
import {
  hireWorkflowAccess,
  hireWorkflowActivationGate,
  hireWorkflowApprovalAuditPolicy,
  hireWorkflowContract,
  hireWorkflowDisplayPolicy,
  hireWorkflowPrivacyPolicy,
  hireWorkflowProgressPolicy,
  hireWorkflowQueryKey,
  hireWorkflowRecoveryPolicy,
  hireWorkflowRequiredSteps,
  hireWorkflowScopePolicy,
  hireWorkflowSensitiveTransitions,
  hireWorkflowStepStateContract,
  inactiveHireWorkflow,
} from "./model";

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

describe("Hire Workflow partial foundation", () => {
  it("models verified operations without inventing orchestration", () => {
    expect(hireWorkflowContract).toMatchObject({
      employeeCreate: "POST /api/v1/hr/employees",
      orchestration: null,
      documents: null,
      outletAssignment: null,
      approvals: null,
      finalActivation: null,
    });
    expect(inactiveHireWorkflow()).toEqual({
      steps: [],
      contractStatus: "partial",
    });
  });

  it("guards each capability independently and cannot complete", () => {
    expect(hireWorkflowAccess(new Set(["hr.employee.manage"]))).toEqual({
      mayEnter: true,
      mayCreateEmployee: true,
      mayProvisionAccount: false,
      mayAssignScope: false,
      mayCompleteWorkflow: false,
    });
    expect(
      hireWorkflowAccess(
        new Set([
          "hr.employee.manage",
          "security.user.manage",
          "security.scope.manage",
        ]),
      ).mayCompleteWorkflow,
    ).toBe(false);
  });

  it("keys all reads by all five scopes and clears drafts on change", () => {
    expect(hireWorkflowQueryKey(scope)).toEqual([
      "hr",
      "hire-workflow",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
    ]);
    expect(hireWorkflowScopePolicy).toMatchObject({
      cancelInFlightOnChange: true,
      clearDraftOnChange: true,
      clearQueriesOnChange: true,
      persistentCache: false,
    });
  });

  it("declares RTL/LTR, Riyadh, exact-money, and privacy boundaries", () => {
    expect(hireWorkflowDisplayPolicy).toEqual({
      localeSource: "application-and-backend-meta",
      directionSource: "application-and-backend-meta",
      identifiers: "bidi-isolated-when-present",
      instantTimezone: "Asia/Riyadh",
      instantSource: "backend-only-not-applicable",
      moneySource: "backend-exact-values-only-not-applicable",
      currencySource: "backend-code-only-not-applicable",
      clientFinancialCalculations: false,
    });
    expect(hireWorkflowPrivacyPolicy).toMatchObject({
      urlPayloads: false,
      persistentStorage: false,
      persistentQueryCache: false,
      logPayloads: false,
      analyticsPayloads: false,
      screenshotsContainApplicantOrEmployeeData: false,
      fixturesContainRealPersonalData: false,
    });
  });

  it("defines required steps without inventing states or transitions", () => {
    expect(hireWorkflowRequiredSteps).toEqual([
      "accepted-application-or-manual-hire",
      "identity",
      "documents",
      "employee-creation",
      "account-provisioning",
      "roles-and-scopes",
      "outlet-assignment",
      "approvals",
      "activation",
    ]);
    expect(hireWorkflowStepStateContract).toBeNull();
  });

  it("keeps progress, blockers, and recovery server-owned and fail-closed", () => {
    expect(hireWorkflowProgressPolicy).toEqual({
      owner: "server",
      browserTransaction: false,
      progressPersistence: "required-but-absent",
      blockersPersistence: "required-but-absent",
      refreshSafeResume: "required-but-absent",
      retryToken: "required-but-absent",
      optimisticVersion: "required-but-absent",
    });
    expect(hireWorkflowRecoveryPolicy).toMatchObject({
      automaticBrowserRollback: false,
      blindRetry: false,
      partialAccountFailure: "server-compensation-required-but-absent",
      partialDocumentFailure: "server-resume-required-but-absent",
    });
  });

  it("requires server approvals and audit at every sensitive transition", () => {
    expect(hireWorkflowSensitiveTransitions).toEqual([
      "application-acceptance",
      "identity-confirmation",
      "document-acceptance",
      "employee-creation",
      "account-provisioning",
      "role-scope-assignment",
      "outlet-assignment",
      "final-activation",
    ]);
    expect(hireWorkflowApprovalAuditPolicy).toMatchObject({
      approvalOwner: "server",
      auditOwner: "server",
      approvalContract: "required-but-absent",
      auditReferenceContract: "required-but-absent",
      clientGeneratedApproval: false,
      clientGeneratedAuditRecord: false,
    });
  });

  it("keeps the route non-functional behind the activation gate", () => {
    expect(hireWorkflowActivationGate).toEqual({
      featureFlag: "hireWorkflow",
      defaultEnabled: false,
      navigationEntry: false,
      prefetch: false,
      apiActivityWhileDisabled: false,
      functionalScreenWhileDisabled: false,
      requiresOrchestration: "IFM-BE-032",
      requiresAcceptedDecision: "ADR-036",
    });
  });

  it("renders equivalent Arabic and English partial boundaries", () => {
    const { rerender } = render(<HireWorkflowPage locale="en" scope={scope} />);
    expect(
      screen.getByRole("heading", { name: "Hire Workflow" }),
    ).toBeVisible();
    expect(screen.getByRole("status")).toHaveTextContent(
      "Hire Workflow is incomplete",
    );
    rerender(<HireWorkflowPage locale="ar" scope={scope} />);
    expect(screen.getByRole("heading", { name: "مسار التوظيف" })).toBeVisible();
  });

  it.each([
    ["loading", "Checking the workflow", "status", "true"],
    ["empty", "No hire workflow", "status", null],
    ["filtered-empty", "No matching hire workflow", "status", null],
    ["disabled", "The workflow is disabled", "status", null],
    ["permission-limited", "Access is unavailable", "status", null],
    ["not-found", "Page unavailable", "alert", null],
    ["validation", "The request could not be validated", "alert", null],
    ["conflict", "The server data has changed", "alert", null],
    ["stale-version", "The displayed data is stale", "alert", null],
    ["rate-limited", "Too many requests", "alert", null],
    ["integration-error", "The service is unavailable", "alert", null],
    ["offline", "You are offline", "alert", null],
    ["submitting", "Submitting request", "status", "true"],
    ["contract-unavailable", "Hire Workflow is incomplete", "status", null],
    ["success", "The workflow is not activated", "status", null],
  ] as const)("renders %s safely", (kind, label, role, busy) => {
    render(
      <HireWorkflowPage
        locale="en"
        scope={scope}
        state={
          kind === "success" ? { kind, data: inactiveHireWorkflow() } : { kind }
        }
      />,
    );
    const region = screen.getByRole(role);
    expect(region).toHaveTextContent(label);
    if (busy) expect(region).toHaveAttribute("aria-busy", busy);
  });
});
