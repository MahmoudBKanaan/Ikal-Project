import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { TerminationWorkflowPage } from "./TerminationWorkflowPage";
import {
  terminationWorkflowAccess,
  terminationWorkflowActivationGate,
  terminationWorkflowBlockerPolicy,
  terminationWorkflowContract,
  terminationWorkflowDisplayPolicy,
  terminationWorkflowDomainRequirements,
  terminationWorkflowHistoryRetentionPolicy,
  terminationWorkflowMutationPolicy,
  terminationWorkflowPermissions,
  terminationWorkflowPrivacyPolicy,
  terminationWorkflowQueryKey,
  terminationWorkflowRevocationPolicy,
  terminationWorkflowResponsivePolicy,
  terminationWorkflowRoutePolicy,
  terminationWorkflowScopePolicy,
  unavailableTerminationWorkflow,
} from "./model";

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

describe("Termination Workflow partial foundation", () => {
  it("does not invent a termination operation, permission, or adapter", () => {
    expect(terminationWorkflowPermissions.termination).toBeNull();
    expect(terminationWorkflowContract).toMatchObject({
      employeeRead: "GET /api/v1/hr/employees/{employeeId}",
      termination: null,
      approvals: null,
      accessDisable: null,
      sessionRevocation: null,
    });
    expect(
      unavailableTerminationWorkflow("00000000-0000-4000-8000-000000000001"),
    ).toEqual({
      employeeId: "00000000-0000-4000-8000-000000000001",
      contractStatus: "partial",
      actionable: false,
    });
  });

  it("fails the route and termination action closed", () => {
    expect(
      terminationWorkflowAccess(
        new Set(["hr.employee.manage", "security.user.manage"]),
      ),
    ).toEqual({
      mayEnter: false,
      mayTerminate: false,
      mayDisableAccess: true,
      mayCompleteWorkflow: false,
    });
  });

  it("keys reads by employee and every scope and clears on scope change", () => {
    expect(
      terminationWorkflowQueryKey(
        "00000000-0000-4000-8000-000000000001",
        scope,
      ),
    ).toEqual([
      "hr",
      "termination-workflow",
      "00000000-0000-4000-8000-000000000001",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
    ]);
    expect(terminationWorkflowScopePolicy).toMatchObject({
      backendAuthorizationFinal: true,
      cancelInFlightOnChange: true,
      clearDraftOnChange: true,
      clearQueriesOnChange: true,
      closeSensitiveViewOnChange: true,
      persistentCache: false,
    });
  });

  it("registers a default-false lazy direct-refresh quarantine", () => {
    expect(terminationWorkflowRoutePolicy).toEqual({
      featureFlag: "terminationWorkflow",
      defaultEnabled: false,
      navigationEntry: false,
      directRefresh: true,
      uuidOnlyEmployeeId: true,
      lazy: true,
      prefetchWhileDisabled: false,
      apiActivityWhileDisabled: false,
    });
  });

  it("defines equivalent responsive behavior without hover-only controls", () => {
    expect(terminationWorkflowResponsivePolicy).toEqual({
      desktop: "summary-and-policy-aside",
      tablet: "stacked-summary-and-policy",
      mobile: "single-column-equivalent-content",
      hoverOnlyBehavior: false,
      equivalentFieldsAndActions: true,
      minimumTouchTargetPx: 44,
    });
  });

  it("defines bidi, Riyadh-time, exact-money, and privacy boundaries", () => {
    expect(terminationWorkflowDisplayPolicy).toEqual({
      localeSource: "application-and-backend-meta",
      directionSource: "application-and-backend-meta",
      identifiers: "bdi",
      instantTimezone: "Asia/Riyadh",
      instantSource: "backend-only-not-applicable-until-contract",
      dateOnlyTimezoneConversion: false,
      moneySource: "backend-exact-values-only-not-applicable",
      currencySource: "backend-code-only-not-applicable",
      clientFinancialCalculations: false,
    });
    expect(terminationWorkflowPrivacyPolicy).toMatchObject({
      employeeIdInPath: "required-route-identifier-only",
      queryParameters: false,
      sensitivePayloadsInUrl: false,
      persistentStorage: false,
      persistentQueryCache: false,
      logPayloads: false,
      analyticsPayloads: false,
      screenshotsContainEmployeeData: false,
      fixturesContainRealPersonalData: false,
    });
  });

  it("records required termination fields without inventing domain values", () => {
    expect(terminationWorkflowDomainRequirements).toEqual({
      states: "server-enum-required-but-absent",
      reason: "server-taxonomy-required-but-absent",
      effectiveDateTime: "server-policy-required-but-absent",
      documentChecklist: "server-projection-required-but-absent",
      accessDisableTiming: "server-policy-required-but-absent",
      assetReturn: "server-checklist-required-but-absent",
      openRequestChecks: "server-blockers-required-but-absent",
      approvals: "server-workflow-required-but-absent",
      retentionEffects: "approved-policy-required-but-absent",
    });
  });

  it("requires one idempotent audited server workflow", () => {
    expect(terminationWorkflowMutationPolicy).toEqual({
      owner: "server",
      endpoint: "required-but-absent",
      browserCallChain: false,
      idempotencyKey: "required",
      optimisticVersion: "required",
      auditReference: "required",
      duplicateSubmission: false,
      retry: "explicit-after-latest-state-only",
    });
  });

  it("keeps revocation and blockers server-owned", () => {
    expect(terminationWorkflowRevocationPolicy).toMatchObject({
      futureDated: "server-scheduled-required-but-absent",
      immediate: "server-atomic-required-but-absent",
      browserTimersAuthoritative: false,
      securityUserManageAuthorizesTermination: false,
    });
    expect(terminationWorkflowBlockerPolicy).toEqual({
      source: "server",
      unresolvedBlockersVisible: true,
      clientInferredBlockers: false,
      completionBlockedWhenUnresolved: true,
      irreversibleConfirmation: true,
      confirmationIncludesServerSummary: true,
      typedReasonWhenRequiredByServer: true,
    });
  });

  it("preserves server history without inventing retention periods", () => {
    expect(terminationWorkflowHistoryRetentionPolicy).toEqual({
      historyOwner: "server",
      preserveEmployeeHistory: true,
      destructiveEmployeeDelete: false,
      immutableTerminationTimeline: "required-but-absent",
      auditReference: "required-but-absent",
      retentionPolicy: "approved-policy-required-but-absent",
      browserRetentionAuthority: false,
      browserPersistentCopy: false,
    });
  });

  it("keeps the route non-functional until every activation dependency exists", () => {
    expect(terminationWorkflowActivationGate).toEqual({
      featureFlag: "terminationWorkflow",
      defaultEnabled: false,
      navigationEntry: false,
      prefetch: false,
      apiActivityWhileDisabled: false,
      mutationWhileDisabled: false,
      functionalScreenWhileDisabled: false,
      requiresAcceptedDecision: "ADR-037",
      requiresProductDecision: "P0D-012",
      requiresBackendWorkflow: "IFM-BE-033",
      requiresFrozenOpenApi: true,
      requiresExternalSignOffs: true,
    });
  });

  it.each([
    ["loading", "Checking the workflow"],
    ["empty", "No termination workflow"],
    ["filtered-empty", "No matching workflow"],
    ["permission-limited", "Access is unavailable"],
    ["not-found", "Page unavailable"],
    ["validation", "The request could not be validated"],
    ["conflict", "The server data has changed"],
    ["stale-version", "The displayed data is stale"],
    ["rate-limited", "Too many requests"],
    ["integration-error", "The service is unavailable"],
    ["offline", "You are offline"],
    ["disabled", "The workflow is disabled"],
    ["submitting", "Submitting request"],
    ["contract-unavailable", "Termination Workflow is incomplete"],
    ["success", "The workflow is not activated"],
  ] as const)(
    "renders the %s state without uncontracted actions",
    (kind, text) => {
      const id = "00000000-0000-4000-8000-000000000001";
      render(
        <TerminationWorkflowPage
          employeeId={id}
          locale="en"
          scope={scope}
          state={
            kind === "success"
              ? { kind, data: unavailableTerminationWorkflow(id) }
              : { kind }
          }
        />,
      );
      expect(screen.getByText(text)).toBeInTheDocument();
      expect(screen.getByText(id).tagName).toBe("BDI");
      expect(screen.queryByRole("button")).not.toBeInTheDocument();
      expect(document.querySelector("form")).not.toBeInTheDocument();
    },
  );

  it("renders localized RTL/LTR-equivalent content", () => {
    const id = "00000000-0000-4000-8000-000000000001";
    const { rerender } = render(
      <TerminationWorkflowPage employeeId={id} locale="en" scope={scope} />,
    );
    expect(
      screen.getByRole("heading", { name: "Termination Workflow", level: 1 }),
    ).toBeInTheDocument();
    expect(
      screen.getByText("Termination Workflow is incomplete"),
    ).toBeInTheDocument();

    rerender(
      <TerminationWorkflowPage employeeId={id} locale="ar" scope={scope} />,
    );
    expect(
      screen.getByRole("heading", { name: "مسار إنهاء الخدمة", level: 1 }),
    ).toBeInTheDocument();
    expect(screen.getByText(id).tagName).toBe("BDI");
  });
});
