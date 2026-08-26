import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it } from "vitest";
import { BlacklistPage } from "./BlacklistPage";
import { Permission } from "@shared/permissions/permission-catalogue";
import { generatedOperation } from "@shared/api/adapters/generated-operations";
import {
  adaptBlacklistCase,
  allowedActions,
  blacklistAuthorityPolicy,
  blacklistContractStatus,
  blacklistPrivacyPolicy,
  blacklistQueryKey,
  caseRestrictsOrdering,
  mayActivateBlacklist,
  maySubmitBlacklistAction,
  orderContextMatchesExactScope,
  selectedExactScope,
  type BlacklistCase,
} from "./model";
import { parseUtcInstant } from "@shared/api/adapters/date-time";

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

const now = new Date("2026-08-23T12:00:00Z");

function sampleCase(overrides: Partial<BlacklistCase> = {}): BlacklistCase {
  return {
    id: "00000000-0000-4000-8000-000000000016",
    customerId: "00000000-0000-4000-8000-000000000099",
    scopeType: "BRAND",
    scopeId: "brand",
    reasonCode: "FRAUD",
    reason: "Repeated checkout abuse",
    evidence: "Investigation note",
    status: "ACTIVE",
    startsAt: parseUtcInstant("2026-08-01T00:00:00Z"),
    endsAt: null,
    reviewerId: "reviewer",
    createdBy: "creator",
    createdAt: parseUtcInstant("2026-08-01T00:00:00Z"),
    version: 1,
    restrictsOrdering: true,
    ...overrides,
  };
}

describe("IFM-16 blacklist cases", () => {
  it("records the approved case contract", () => {
    expect(blacklistContractStatus).toEqual({
      auditedDomainServiceExists: true,
      httpApiExists: true,
      responseDtoExists: true,
      openApiExists: true,
      mvpScopeApproved: true,
      routePermissionApproved: true,
    });
    expect(generatedOperation("blacklistCases").method).toBe("GET");
    expect(generatedOperation("activateBlacklist").method).toBe("POST");
    expect(generatedOperation("expireBlacklist").method).toBe("POST");
    expect(generatedOperation("restoreBlacklist").method).toBe("POST");
    expect(generatedOperation("updateBlacklist").method).toBe("PATCH");
  });

  it("keys reads by the selected exact scope", () => {
    expect(selectedExactScope(scope)).toEqual({
      type: "KITCHEN",
      id: "kitchen",
    });
    expect(blacklistQueryKey(scope, { status: "ACTIVE" })).toEqual([
      "customers",
      "blacklist",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
      "KITCHEN",
      "kitchen",
      "ACTIVE",
    ]);
  });

  it("keeps high-risk actions closed without confirmation and reason", () => {
    expect(blacklistAuthorityPolicy.actionRequiresReason).toBe(true);
    expect(
      maySubmitBlacklistAction({
        actionPermission: Permission.BlacklistManage,
        effectivePermissions: new Set([Permission.BlacklistManage]),
        confirmed: false,
        reason: "Reviewed reason",
        auditAcknowledged: true,
      }),
    ).toBe(false);
    expect(
      maySubmitBlacklistAction({
        actionPermission: Permission.BlacklistManage,
        effectivePermissions: new Set([Permission.BlacklistManage]),
        confirmed: true,
        reason: "Reviewed reason",
        auditAcknowledged: true,
      }),
    ).toBe(true);
    expect(
      mayActivateBlacklist({
        featureFlag: true,
        productDecisionApproved: true,
        httpApiAvailable: true,
        permissionsApproved: true,
        openApiAvailable: true,
      }),
    ).toBe(true);
    expect(blacklistPrivacyPolicy.persistentCacheAllowed).toBe(false);
  });

  it("blocks ordering only for the exact active scope and restores eligibility", () => {
    const matching = {
      companyId: "company",
      legalEntityId: "legal",
      brandId: "brand",
      outletId: "outlet",
      kitchenId: "kitchen",
      salesChannelId: "channel",
    };
    const otherBrand = { ...matching, brandId: "other-brand" };
    const activeBrand = sampleCase();
    expect(orderContextMatchesExactScope("BRAND", "brand", matching)).toBe(
      true,
    );
    expect(orderContextMatchesExactScope("BRAND", "brand", otherBrand)).toBe(
      false,
    );
    expect(caseRestrictsOrdering(activeBrand, matching, now)).toBe(true);
    expect(caseRestrictsOrdering(activeBrand, otherBrand, now)).toBe(false);
    expect(
      caseRestrictsOrdering(
        sampleCase({ status: "LIFTED", restrictsOrdering: false }),
        matching,
        now,
      ),
    ).toBe(false);
    expect(
      caseRestrictsOrdering(
        sampleCase({ status: "DRAFT", restrictsOrdering: false }),
        matching,
        now,
      ),
    ).toBe(false);
    expect(
      caseRestrictsOrdering(
        sampleCase({
          scopeType: "OUTLET",
          scopeId: "outlet",
        }),
        { ...matching, outletId: "other-outlet" },
        now,
      ),
    ).toBe(false);
    expect(allowedActions("DRAFT")).toEqual(["draft", "activate"]);
    expect(allowedActions("ACTIVE")).toEqual(["expire", "restore"]);
    expect(allowedActions("EXPIRED")).toEqual(["restore"]);
    expect(allowedActions("LIFTED")).toEqual([]);
  });

  it("adapts the backend case projection without inventing risk scores", () => {
    const adapted = adaptBlacklistCase({
      id: "00000000-0000-4000-8000-000000000016",
      customerId: "00000000-0000-4000-8000-000000000099",
      scopeType: "BRAND",
      scopeId: "brand",
      reasonCode: "FRAUD",
      reason: "Repeated checkout abuse",
      evidence: "Investigation note",
      status: "ACTIVE",
      startsAt: "2026-08-01T00:00:00Z",
      endsAt: null,
      reviewerId: "reviewer",
      createdBy: "creator",
      createdAt: "2026-08-01T00:00:00Z",
      version: 1,
      restrictsOrdering: true,
    });
    expect(adapted.restrictsOrdering).toBe(true);
    expect(adapted.reviewerId).toBe("reviewer");
  });

  it("renders the queue with scope, reason, evidence, validity, state, and reviewer", () => {
    render(
      <MemoryRouter>
        <BlacklistPage
          canManage
          locale="en"
          scope={scope}
          state={{ kind: "success", cases: [sampleCase()] }}
          view="queue"
        />
      </MemoryRouter>,
    );
    expect(
      screen.getByRole("heading", { name: "Customer restriction cases" }),
    ).toBeVisible();
    expect(screen.getByText("BRAND — Brand")).toBeVisible();
    expect(screen.getByText("Repeated checkout abuse")).toBeVisible();
    expect(screen.getByText("Investigation note")).toBeVisible();
    expect(screen.getByText("ACTIVE")).toBeVisible();
    expect(screen.getByText("reviewer")).toBeVisible();
    expect(screen.getByRole("button", { name: "Expire" })).toBeVisible();
    expect(screen.getByRole("button", { name: "Restore" })).toBeVisible();
    expect(
      screen.getByRole("link", { name: "Create draft case" }),
    ).toHaveAttribute("href", "/customers/blacklist/new");
  });

  it("renders the editor for a draft case", () => {
    render(
      <MemoryRouter>
        <BlacklistPage
          canManage
          editorCase={sampleCase({ status: "DRAFT" })}
          locale="en"
          scope={scope}
          state={{ kind: "success", cases: [] }}
          view="editor"
        />
      </MemoryRouter>,
    );
    expect(screen.getByRole("button", { name: "Save draft" })).toBeVisible();
    expect(screen.getByLabelText("Reason")).toBeVisible();
    expect(screen.getByLabelText("Evidence")).toBeVisible();
    expect(screen.getByLabelText("Scope type")).toBeVisible();
    expect(
      screen.getByRole("heading", { name: "Subject and scope" }),
    ).toBeVisible();
    expect(
      screen.getByRole("heading", { name: "Decision basis" }),
    ).toBeVisible();
    expect(
      screen.getByRole("heading", { name: "Active window" }),
    ).toBeVisible();
    expect(screen.getByRole("link", { name: "Cancel" })).toHaveAttribute(
      "href",
      "/customers/blacklist",
    );
  });
});
