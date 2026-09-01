import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { useState } from "react";
import { describe, expect, it, vi } from "vitest";
import { ScopesPage } from "./ScopesPage";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  adaptAccessScopeListItem,
  hasExactEffectiveScope,
  isExplicitlyAssignableScope,
  reconcileExactEffectiveScope,
  scopesAccess,
  scopesContract,
  scopesDisplayPolicy,
  scopesPrivacyPolicy,
  scopesQueryKey,
  scopeTypeDetails,
  supportedScopeTypeDetails,
} from "./model";
import { generatedScopeTypes } from "@shared/scope/scope-catalogue";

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
      scopesAccess(
        new Set([Permission.SecurityScopeRead, Permission.SecurityUserRead]),
      ),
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
      allEightScopeTypes: true,
      typeSpecificDetails: true,
      exactScopeSemantics: true,
      implicitParentInheritance: false,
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

  it("defines type-specific bilingual labels and details for all eight canonical types", () => {
    const english = supportedScopeTypeDetails("en");
    const arabic = supportedScopeTypeDetails("ar");
    expect(english.map((item) => item.type)).toEqual(generatedScopeTypes);
    expect(arabic.map((item) => item.type)).toEqual(generatedScopeTypes);
    expect(english).toHaveLength(8);
    for (const type of generatedScopeTypes) {
      const details = scopeTypeDetails(type, "en");
      expect(details.type).toBe(type);
      expect(details.label.length).toBeGreaterThan(0);
      expect(details.targetLabel.length).toBeGreaterThan(0);
      expect(details.description.length).toBeGreaterThan(0);
      expect(scopeTypeDetails(type, "ar").label).not.toBe(
        scopeTypeDetails(type, "en").label,
      );
    }
    expect(isExplicitlyAssignableScope("IKAL_COMPANY")).toBe(false);
    expect(
      isExplicitlyAssignableScope(
        "IKAL_COMPANY",
        {
          userType: "INTERNAL",
          roleCodes: ["system.admin"],
          status: "ACTIVE",
        },
        true,
      ),
    ).toBe(true);
    expect(
      isExplicitlyAssignableScope(
        "IKAL_COMPANY",
        {
          userType: "EMPLOYEE",
          roleCodes: ["system.admin"],
          status: "ACTIVE",
        },
        true,
      ),
    ).toBe(false);
    expect(
      isExplicitlyAssignableScope(
        "IKAL_COMPANY",
        {
          userType: "INTERNAL",
          roleCodes: ["system.admin"],
          status: "DISABLED",
        },
        true,
      ),
    ).toBe(false);
    expect(isExplicitlyAssignableScope("SELF")).toBe(false);
    expect(isExplicitlyAssignableScope("SALES_CHANNEL")).toBe(true);
  });

  it("matches effective access by exact type and identifier without parent inheritance", () => {
    const item = adaptAccessScopeListItem({
      id,
      ikalCompanyId: id,
      scopeType: "OUTLET",
      scopeId: targetId,
      nameEn: "Outlet",
      nameAr: "منفذ",
    });
    expect(
      hasExactEffectiveScope(
        {
          userId: id,
          resolvedScopes: [{ type: "BRAND", resourceId: targetId }],
        },
        id,
        item,
      ),
    ).toBe(false);
    expect(
      hasExactEffectiveScope(
        {
          userId: id,
          resolvedScopes: [{ type: "OUTLET", resourceId: targetId }],
        },
        id,
        item,
      ),
    ).toBe(true);
    expect(
      hasExactEffectiveScope(
        {
          userId: targetId,
          resolvedScopes: [{ type: "OUTLET", resourceId: targetId }],
        },
        id,
        item,
      ),
    ).toBe(false);
  });

  it("reconciles an exact assignment immediately without changing other scopes", () => {
    const item = adaptAccessScopeListItem({
      id,
      ikalCompanyId: id,
      scopeType: "OUTLET",
      scopeId: targetId,
      nameEn: "Outlet",
      nameAr: "منفذ",
    });
    const initial = {
      userId: id,
      resolvedScopes: [{ type: "BRAND" as const, resourceId: targetId }],
    };

    const assigned = reconcileExactEffectiveScope(initial, id, item, true);
    expect(assigned?.resolvedScopes).toEqual([
      { type: "BRAND", resourceId: targetId },
      { type: "OUTLET", resourceId: targetId },
    ]);
    expect(
      reconcileExactEffectiveScope(assigned, id, item, false)?.resolvedScopes,
    ).toEqual([{ type: "BRAND", resourceId: targetId }]);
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
    expect(screen.getAllByText("(BRAND)")[0]?.tagName).toBe("BDI");
    expect(screen.getAllByText("Test Brand").length).toBeGreaterThan(0);
    expect(screen.queryByText(targetId)).not.toBeInTheDocument();
    expect(screen.queryByText(id)).not.toBeInTheDocument();
    expect(screen.queryByText("Activation status")).not.toBeInTheDocument();
    rerender(<ScopesPage locale="ar" scope={scope} />);
    expect(
      screen.getByRole("heading", { name: "نطاقات الصلاحيات" }),
    ).toBeVisible();
  });

  it("expands the scope reference and derives assign/remove controls from exact effective access", async () => {
    const item = adaptAccessScopeListItem({
      id,
      ikalCompanyId: id,
      scopeType: "OUTLET",
      scopeId: targetId,
      nameEn: "Abha Outlet",
      nameAr: "منفذ أبها",
    });
    const user = {
      id,
      companyId: id,
      displayName: "Scope Operator",
      maskedEmail: null,
      maskedPhone: null,
      userType: "INTERNAL",
      status: "ACTIVE",
      mfaEnabled: false,
      lastLoginAt: null,
      accountLocked: false,
      activeSessionCount: 0,
      roleCodes: [],
      assignedScopes: [],
      technicalRole: false,
    } as const;
    const { rerender } = render(
      <ScopesPage
        locale="en"
        scope={scope}
        state={{ kind: "success", scopes: [item] }}
        mayManage
        mayReadUsers
        users={[user]}
        selectedUserId={id}
        access={{
          userId: id,
          ikalCompanyId: id,
          effectivePermissions: [],
          resolvedScopes: [{ type: "BRAND", resourceId: targetId }],
        }}
        onAssign={() => Promise.resolve()}
        onRemove={() => Promise.resolve()}
      />,
    );
    const referenceToggle = screen.getByRole("button", {
      name: "Scope reference",
    });
    expect(referenceToggle).toHaveAttribute("aria-expanded", "false");
    expect(
      screen.queryByRole("heading", { name: "Eight supported scope types" }),
    ).not.toBeInTheDocument();
    await userEvent.click(referenceToggle);
    expect(referenceToggle).toHaveAttribute("aria-expanded", "true");
    expect(
      screen.getByRole("heading", { name: "Eight supported scope types" }),
    ).toBeVisible();
    const effectiveAccessHeading = screen.getByRole("heading", {
      name: "Exact effective access",
    });
    const catalogueHeading = screen.getByRole("heading", {
      name: "Permission-scope catalogue",
    });
    expect(
      effectiveAccessHeading.compareDocumentPosition(catalogueHeading) &
        Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy();
    for (const type of generatedScopeTypes) {
      expect(screen.getAllByText(`(${type})`).length).toBeGreaterThan(0);
    }
    expect(
      screen.getByRole("button", { name: "Assign exact scope" }),
    ).toBeVisible();
    expect(screen.getByText("Not granted for this exact scope")).toBeVisible();

    rerender(
      <ScopesPage
        locale="en"
        scope={scope}
        state={{ kind: "success", scopes: [item] }}
        mayManage
        mayReadUsers
        users={[user]}
        selectedUserId={id}
        access={{
          userId: id,
          ikalCompanyId: id,
          effectivePermissions: [],
          resolvedScopes: [{ type: "OUTLET", resourceId: targetId }],
        }}
        onAssign={() => Promise.resolve()}
        onRemove={() => Promise.resolve()}
      />,
    );
    expect(
      screen.getByRole("button", { name: "Remove exact scope" }),
    ).toBeVisible();
    expect(screen.getByText("Granted for this exact scope")).toBeVisible();
  });

  it("keeps assignment inside the confirmation workflow and waits for completion", async () => {
    const item = adaptAccessScopeListItem({
      id,
      ikalCompanyId: id,
      scopeType: "OUTLET",
      scopeId: targetId,
      nameEn: "Abha Outlet",
      nameAr: "منفذ أبها",
    });
    const user = {
      id,
      companyId: id,
      displayName: "Scope Operator",
      maskedEmail: null,
      maskedPhone: null,
      userType: "INTERNAL",
      status: "ACTIVE",
      mfaEnabled: false,
      lastLoginAt: null,
      accountLocked: false,
      activeSessionCount: 0,
      roleCodes: [],
      assignedScopes: [],
      technicalRole: false,
    } as const;
    let finishAssignment: (() => void) | undefined;
    const onAssign = vi.fn(
      () =>
        new Promise<void>((resolve) => {
          finishAssignment = resolve;
        }),
    );
    const interaction = userEvent.setup();
    render(
      <ScopesPage
        locale="en"
        scope={scope}
        state={{ kind: "success", scopes: [item] }}
        mayManage
        mayReadUsers
        users={[user]}
        selectedUserId={id}
        access={{
          userId: id,
          ikalCompanyId: id,
          effectivePermissions: [],
          resolvedScopes: [],
        }}
        onAssign={onAssign}
        onRemove={() => Promise.resolve()}
      />,
    );

    await interaction.click(
      screen.getByRole("button", { name: "Assign exact scope" }),
    );
    const confirmation = screen.getByRole("dialog", {
      name: "Assign exact scope",
    });
    await interaction.click(
      within(confirmation).getByRole("button", { name: "Assign scope" }),
    );

    expect(onAssign).toHaveBeenCalledWith(id, id);
    expect(within(confirmation).getByRole("status")).toHaveTextContent(
      "Saving scope",
    );
    expect(confirmation).toBeInTheDocument();

    finishAssignment?.();
    await waitFor(() => {
      expect(
        screen.queryByRole("dialog", { name: "Assign exact scope" }),
      ).toBeNull();
    });
  });

  it("opens and closes canonical scope detail from the catalogue button", async () => {
    const item = adaptAccessScopeListItem({
      id,
      ikalCompanyId: id,
      scopeType: "BRAND",
      scopeId: targetId,
      nameEn: "Test Brand",
      nameAr: "علامة اختبار",
    });
    function DetailHarness() {
      const [detail, setDetail] = useState<typeof item | null>(null);
      return (
        <ScopesPage
          locale="en"
          scope={scope}
          state={{ kind: "success", scopes: [item] }}
          detail={detail}
          detailStatus={detail === null ? "idle" : "success"}
          onCloseDetail={() => {
            setDetail(null);
          }}
          onSelect={() => {
            setDetail(item);
          }}
        />
      );
    }
    const user = userEvent.setup();
    render(<DetailHarness />);
    const details = screen.getByRole("button", { name: "Details" });
    expect(details).toHaveAttribute("aria-haspopup", "dialog");

    await user.click(details);

    expect(details).toHaveAttribute("aria-expanded", "true");
    expect(screen.getByRole("dialog", { name: "Scope detail" })).toBeVisible();
    expect(screen.getByText("Resource identifier")).toBeVisible();
    expect(
      screen.getByRole("button", { name: "Close scope detail" }),
    ).toHaveFocus();

    await user.click(screen.getByRole("button", { name: "Done" }));

    expect(screen.queryByRole("dialog", { name: "Scope detail" })).toBeNull();
  });

  it("shows detail loading feedback and provides a recoverable retry state", async () => {
    const item = adaptAccessScopeListItem({
      id,
      ikalCompanyId: id,
      scopeType: "BRAND",
      scopeId: targetId,
      nameEn: "Test Brand",
      nameAr: "علامة اختبار",
    });
    const retry = vi.fn();
    const { rerender } = render(
      <ScopesPage
        locale="en"
        scope={scope}
        state={{ kind: "success", scopes: [item] }}
        detail={item}
        detailStatus="loading"
        onCloseDetail={() => undefined}
        onRetryDetail={retry}
      />,
    );
    expect(
      screen.getByRole("dialog", { name: "Scope detail" }),
    ).toHaveAttribute("aria-busy", "true");
    expect(screen.getByText("Loading the latest scope details")).toBeVisible();

    rerender(
      <ScopesPage
        locale="en"
        scope={scope}
        state={{ kind: "success", scopes: [item] }}
        detail={item}
        detailStatus="error"
        onCloseDetail={() => undefined}
        onRetryDetail={retry}
      />,
    );
    expect(screen.getByRole("alert")).toHaveTextContent(
      "Details could not be refreshed",
    );
    await userEvent.click(screen.getByRole("button", { name: "Retry" }));
    expect(retry).toHaveBeenCalledOnce();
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
