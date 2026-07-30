import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { BlacklistPage } from "./BlacklistPage";
import {
  blacklistAuthorityPolicy,
  blacklistContractStatus,
  blacklistPrivacyPolicy,
  blacklistQueryKey,
  mayActivateBlacklist,
  maySubmitBlacklistAction,
  type BlacklistState,
} from "./model";

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

describe("Blacklist contract gate", () => {
  it("records the service/API boundary without exposing entities", () => {
    expect(blacklistContractStatus).toEqual({
      auditedDomainServiceExists: true,
      httpApiExists: false,
      responseDtoExists: false,
      openApiExists: false,
      mvpScopeApproved: false,
      routePermissionApproved: false,
    });
  });

  it("keys future reads by every scope", () => {
    expect(blacklistQueryKey(scope)).toEqual([
      "customers",
      "blacklist",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
    ]);
  });

  it("requires every activation condition", () => {
    expect(
      mayActivateBlacklist({
        featureFlag: true,
        productDecisionApproved: false,
        httpApiAvailable: false,
        permissionsApproved: false,
        openApiAvailable: false,
      }),
    ).toBe(false);
    expect(
      mayActivateBlacklist({
        featureFlag: true,
        productDecisionApproved: true,
        httpApiAvailable: true,
        permissionsApproved: true,
        openApiAvailable: true,
      }),
    ).toBe(true);
  });

  it("prohibits persistence and observability of restricted case data", () => {
    expect(blacklistPrivacyPolicy).toEqual({
      persistentCacheAllowed: false,
      customerOrCaseDataAllowedInUrl: false,
      payloadsAllowedInLogsOrAnalytics: false,
      clearOnLogoutOrScopeChange: true,
      successProjectionAvailable: false,
    });
  });

  it("never invents fraud, risk, or effective customer status", () => {
    expect(blacklistAuthorityPolicy).toEqual({
      browserCalculatesFraudScore: false,
      browserCalculatesRiskScore: false,
      browserInfersEffectiveCustomerStatus: false,
      irreversibleActionRequiresConfirmation: true,
      actionRequiresReason: true,
      actionRequiresAuditAcknowledgement: true,
    });
  });

  it("fails high-risk case actions closed without every approved input", () => {
    expect(
      maySubmitBlacklistAction({
        actionPermission: null,
        effectivePermissions: new Set(["customer.manage"]),
        confirmed: true,
        reason: "Reviewed reason",
        auditAcknowledged: true,
      }),
    ).toBe(false);
    expect(
      maySubmitBlacklistAction({
        actionPermission: "blacklist.case.restore",
        effectivePermissions: new Set(["blacklist.case.restore"]),
        confirmed: true,
        reason: "Reviewed reason",
        auditAcknowledged: true,
      }),
    ).toBe(true);
  });

  it.each([
    "loading",
    "empty",
    "filtered-empty",
    "permission-limited",
    "validation",
    "conflict",
    "rate-limited",
    "not-found",
    "integration-error",
    "offline",
    "disabled",
    "submitting",
  ] satisfies readonly BlacklistState[])(
    "renders the %s state in English and Arabic without fake controls",
    (state) => {
      const { rerender } = render(
        <BlacklistPage locale="en" scope={scope} state={state} />,
      );
      expect(screen.getByRole("heading", { name: "Blacklist" })).toBeVisible();
      expect(screen.queryByRole("button")).toBeNull();
      expect(screen.queryByRole("form")).toBeNull();
      rerender(<BlacklistPage locale="ar" scope={scope} state={state} />);
      expect(
        screen.getByRole("heading", { name: "القائمة السوداء" }),
      ).toBeVisible();
    },
  );
});
