import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { ScopesPage } from "./ScopesPage";
import {
  adaptAccessScopeListItem,
  scopesAccess,
  scopesContract,
  scopesDisplayPolicy,
  scopesPrivacyPolicy,
  scopesQueryKey,
} from "./model";

const id = "00000000-0000-4000-8000-000000000001";
const targetId = "00000000-0000-4000-8000-000000000002";
const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

describe("Permission Scopes foundation", () => {
  it("strictly adapts the verified backend projection", () => {
    expect(
      adaptAccessScopeListItem({
        id,
        ikalCompanyId: id,
        scopeType: "BRAND",
        scopeId: targetId,
        nameEn: "Test Brand",
        nameAr: "علامة اختبار",
      }),
    ).toEqual({
      accessScopeId: id,
      companyId: id,
      scopeType: "BRAND",
      targetId,
      name: { en: "Test Brand", ar: "علامة اختبار" },
    });
    expect(() =>
      adaptAccessScopeListItem({ id, scopeType: "INVENTED" }),
    ).toThrow();
  });

  it("keeps read, manage, and user-read guards independent", () => {
    expect(
      scopesAccess(new Set(["security.scope.read", "security.user.read"])),
    ).toEqual({ mayRead: true, mayManage: false, mayReadUsers: true });
  });

  it("keys reads by all five current-scope dimensions and normalized search", () => {
    expect(scopesQueryKey(scope, "  Riyadh ")).toEqual([
      "security",
      "scopes",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
      "Riyadh",
    ]);
  });

  it("records unsupported contract boundaries and privacy/display policy", () => {
    expect(scopesContract).toMatchObject({
      catalogue: true,
      serverSearch: true,
      hierarchyRelationships: false,
      removeAssignment: true,
      effectiveAccessPreview: true,
    });
    expect(scopesPrivacyPolicy.persistentCacheAllowed).toBe(false);
    expect(scopesPrivacyPolicy.clearOnLogoutOrScopeChange).toBe(true);
    expect(scopesDisplayPolicy).toMatchObject({
      bidiIsolation: true,
      timeZone: "Asia/Riyadh",
      currency: "not-applicable-no-money-field",
    });
  });

  it("renders bilingual metadata and bidi-safe server values", () => {
    const item = adaptAccessScopeListItem({
      id,
      ikalCompanyId: id,
      scopeType: "BRAND",
      scopeId: targetId,
      nameEn: "Test Brand",
      nameAr: "علامة اختبار",
    });
    const { rerender } = render(
      <ScopesPage
        locale="en"
        scope={scope}
        state={{ kind: "success", scopes: [item] }}
      />,
    );
    expect(
      screen.getByRole("heading", { name: "Permission scopes" }),
    ).toBeVisible();
    expect(screen.getByText("BRAND").tagName).toBe("BDI");
    expect(screen.getByText(targetId).tagName).toBe("BDI");
    rerender(<ScopesPage locale="ar" scope={scope} />);
    expect(
      screen.getByRole("heading", { name: "نطاقات الصلاحيات" }),
    ).toBeVisible();
  });

  it.each([
    ["loading", "Loading scopes", "status", "true"],
    ["empty", "No scopes", "status", null],
    ["filtered-empty", "No matching scopes", "status", null],
    ["permission-limited", "Scope access is unavailable", "status", null],
    ["validation", "Scope validation failed", "alert", null],
    ["conflict", "Scope changed on the server", "alert", null],
    ["rate-limited", "Too many requests", "alert", null],
    ["integration-error", "Scope service is unavailable", "alert", null],
    ["offline", "You are offline", "alert", null],
    ["disabled", "Scope management is unavailable", "status", null],
    ["submitting", "Saving scope", "status", "true"],
    ["not-found", "Page unavailable", "alert", null],
  ] as const)("renders the %s state accessibly", (kind, text, role, busy) => {
    render(<ScopesPage locale="en" scope={scope} state={{ kind }} />);
    const region = screen.getByRole(role);
    expect(region).toHaveTextContent(text);
    if (busy) expect(region).toHaveAttribute("aria-busy", busy);
  });
});
