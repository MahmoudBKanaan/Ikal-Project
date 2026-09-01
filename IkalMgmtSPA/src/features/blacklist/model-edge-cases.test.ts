import { describe, expect, it } from "vitest";
import { parseUtcInstant } from "@shared/api/adapters/date-time";
import {
  adaptBlacklistCase,
  adaptBlacklistCases,
  allowedActions,
  caseRestrictsOrdering,
  mayActivateBlacklist,
  maySubmitBlacklistAction,
  orderContextMatchesExactScope,
  scopeLabel,
  selectedExactScope,
} from "./model";

const order = {
  companyId: "company",
  legalEntityId: "legal",
  brandId: "brand",
  outletId: "outlet",
  kitchenId: "kitchen",
  salesChannelId: "channel",
};

const activeCase = {
  id: "case-1",
  customerId: "customer-1",
  customerName: "Customer",
  customerEmail: null,
  caseName: "Fraud review",
  scopeType: "IKAL_COMPANY",
  scopeId: "company",
  reasonCode: "FRAUD",
  reason: "Confirmed fraud",
  evidence: "Support case 1",
  status: "ACTIVE",
  startsAt: null,
  endsAt: null,
  reviewerId: null,
  reviewerEmail: null,
  createdBy: null,
  createdByEmail: null,
  createdAt: null,
  version: 1,
  restrictsOrdering: true,
} as const;

describe("blacklist model edge cases", () => {
  it("selects the most specific available scope", () => {
    const empty = {
      company: null,
      legalEntity: null,
      brand: null,
      outlet: null,
      kitchen: null,
    };
    expect(selectedExactScope(empty)).toBeNull();
    expect(
      selectedExactScope({
        ...empty,
        company: { id: "company", label: "Company" },
      }),
    ).toEqual({ type: "IKAL_COMPANY", id: "company" });
    expect(
      selectedExactScope({
        ...empty,
        company: { id: "company", label: "Company" },
        legalEntity: { id: "legal", label: "Legal" },
      }),
    ).toEqual({ type: "LEGAL_ENTITY", id: "legal" });
    expect(
      selectedExactScope({ ...empty, brand: { id: "brand", label: "Brand" } }),
    ).toEqual({ type: "BRAND", id: "brand" });
    expect(
      selectedExactScope({
        ...empty,
        outlet: { id: "outlet", label: "Outlet" },
      }),
    ).toEqual({ type: "OUTLET", id: "outlet" });
    expect(
      selectedExactScope({
        ...empty,
        kitchen: { id: "kitchen", label: "Kitchen" },
      }),
    ).toEqual({ type: "KITCHEN", id: "kitchen" });
  });

  it("matches every exact order scope without widening", () => {
    expect(
      orderContextMatchesExactScope("IKAL_COMPANY", "company", order),
    ).toBe(true);
    expect(orderContextMatchesExactScope("LEGAL_ENTITY", "legal", order)).toBe(
      true,
    );
    expect(orderContextMatchesExactScope("BRAND", "brand", order)).toBe(true);
    expect(orderContextMatchesExactScope("OUTLET", "outlet", order)).toBe(true);
    expect(orderContextMatchesExactScope("KITCHEN", "kitchen", order)).toBe(
      true,
    );
    expect(
      orderContextMatchesExactScope("SALES_CHANNEL", "channel", order),
    ).toBe(true);
    expect(
      orderContextMatchesExactScope("DEPARTMENT", "department", order),
    ).toBe(false);
    expect(orderContextMatchesExactScope("BRAND", "other", order)).toBe(false);
  });

  it("enforces status, start, end, and exact-scope ordering windows", () => {
    const now = new Date("2026-08-15T00:00:00Z");
    expect(caseRestrictsOrdering(activeCase, order, now)).toBe(true);
    expect(
      caseRestrictsOrdering({ ...activeCase, status: "DRAFT" }, order, now),
    ).toBe(false);
    expect(
      caseRestrictsOrdering(
        { ...activeCase, startsAt: parseUtcInstant("2026-08-16T00:00:00Z") },
        order,
        now,
      ),
    ).toBe(false);
    expect(
      caseRestrictsOrdering(
        { ...activeCase, endsAt: parseUtcInstant("2026-08-15T00:00:00Z") },
        order,
        now,
      ),
    ).toBe(false);
    expect(
      caseRestrictsOrdering({ ...activeCase, scopeId: "other" }, order, now),
    ).toBe(false);
  });

  it("requires every activation and audited-action guard", () => {
    const activation = {
      featureFlag: true,
      productDecisionApproved: true,
      httpApiAvailable: true,
      permissionsApproved: true,
      openApiAvailable: true,
    };
    expect(mayActivateBlacklist(activation)).toBe(true);
    for (const field of Object.keys(activation)) {
      expect(mayActivateBlacklist({ ...activation, [field]: false })).toBe(
        false,
      );
    }

    const action = {
      actionPermission: "blacklist.manage",
      effectivePermissions: new Set(["blacklist.manage"]),
      confirmed: true,
      reason: "Reviewed evidence",
      auditAcknowledged: true,
    };
    expect(maySubmitBlacklistAction(action)).toBe(true);
    expect(
      maySubmitBlacklistAction({ ...action, actionPermission: null }),
    ).toBe(false);
    expect(
      maySubmitBlacklistAction({ ...action, actionPermission: "invented" }),
    ).toBe(false);
    expect(
      maySubmitBlacklistAction({ ...action, effectivePermissions: new Set() }),
    ).toBe(false);
    expect(maySubmitBlacklistAction({ ...action, confirmed: false })).toBe(
      false,
    );
    expect(maySubmitBlacklistAction({ ...action, reason: " " })).toBe(false);
    expect(
      maySubmitBlacklistAction({ ...action, auditAcknowledged: false }),
    ).toBe(false);
  });

  it("adapts collection envelopes and nullable case metadata", () => {
    expect(adaptBlacklistCases([activeCase])).toHaveLength(1);
    expect(adaptBlacklistCases({ content: [activeCase] })).toHaveLength(1);
    expect(adaptBlacklistCase({ ...activeCase, version: null }).version).toBe(
      0,
    );
    expect(() => adaptBlacklistCases({ content: null })).toThrow();
    expect(() => adaptBlacklistCase(null)).toThrow();
    expect(() =>
      adaptBlacklistCase({ ...activeCase, status: "UNKNOWN" }),
    ).toThrow();
    expect(() => adaptBlacklistCase({ ...activeCase, reason: " " })).toThrow();
  });

  it("labels known scopes bilingually and falls back safely", () => {
    const scope = {
      company: {
        id: "company",
        label: "Company",
        labels: { en: "Ikal", ar: "إيكال" },
      },
      legalEntity: null,
      brand: null,
      outlet: null,
      kitchen: null,
    };
    expect(scopeLabel(scope, "IKAL_COMPANY", "company", "en")).toBe("Ikal");
    expect(scopeLabel(scope, "IKAL_COMPANY", "company", "ar")).toBe("إيكال");
    expect(scopeLabel(scope, "BRAND", "missing", "en")).toBe("BRAND:missing");
    expect(allowedActions("DRAFT")).toEqual(["draft", "activate"]);
    expect(allowedActions("ACTIVE")).toEqual(["expire", "restore"]);
    expect(allowedActions("EXPIRED")).toEqual(["restore"]);
    expect(allowedActions("LIFTED")).toEqual([]);
  });
});
