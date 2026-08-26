import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { vi } from "vitest";
import { SettingsPage } from "./SettingsPage";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  settingsDisplayPolicy,
  settingsPrivacyPolicy,
  settingsQueryKey,
  settingsScopePolicy,
  settingsSectionAccess,
  settingsSections,
  visibleSettingsSections,
} from "./model";

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

describe("Settings foundation", () => {
  it("maps panels independently and never creates a monolithic endpoint", () => {
    expect(settingsSections).toHaveLength(7);
    expect(
      settingsSections.some(({ operation }) => operation === "/settings"),
    ).toBe(false);
    expect(settingsSectionAccess("notifications", new Set())).toEqual({
      mayRead: false,
      mayManage: false,
    });
    expect(
      settingsSectionAccess(
        "notifications",
        new Set([Permission.NotificationRead, Permission.NotificationManage]),
      ),
    ).toEqual({ mayRead: true, mayManage: true });
    expect(settingsSectionAccess("company", new Set())).toEqual({
      mayRead: false,
      mayManage: false,
    });
  });

  it("filters permissioned panels without expanding access", () => {
    const visible = visibleSettingsSections(
      new Set([Permission.NotificationRead]),
    );
    expect(visible.map(({ code }) => code)).toEqual([
      "profile",
      "notifications",
    ]);
    expect(visible.some(({ code }) => code === "company")).toBe(false);
    expect(
      visibleSettingsSections(new Set([Permission.IntegrationRead])).map(
        ({ code }) => code,
      ),
    ).toEqual(["profile", "providerHealth", "integrations"]);
    expect(
      visibleSettingsSections(
        new Set([Permission.OrganizationDepartmentRead]),
      ).map(({ code }) => code),
    ).toEqual(["profile", "company"]);
  });

  it("configures the automatic kitchen printer for the selected outlet", async () => {
    const save = vi.fn();
    render(
      <SettingsPage
        locale="en"
        onSavePrinter={save}
        permissions={new Set([Permission.ConfigManage])}
        scope={scope}
        state={{ kind: "success" }}
      />,
    );
    const host = screen.getByLabelText("Network host");
    await userEvent.type(host, "192.168.1.50");
    await userEvent.click(
      screen.getByRole("button", { name: "Save printer setting" }),
    );
    expect(save).toHaveBeenCalledWith({
      displayName: "Kitchen printer",
      host: "192.168.1.50",
      port: 9100,
      enabled: true,
      version: 0,
    });
  });

  it("keys every section by the complete selected scope", () => {
    expect(settingsQueryKey(scope, "notifications")).toEqual([
      "settings",
      "notifications",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
    ]);
    expect(settingsScopePolicy).toMatchObject({
      cacheIncludesCompleteScope: true,
      cancelInFlightOnChange: true,
      clearQueriesOnChange: true,
      closeDetailOnChange: true,
      persistentSensitiveCache: false,
    });
    expect(
      settingsQueryKey(
        {
          ...scope,
          department: { id: "department", label: "Department" },
          salesChannel: { id: "channel", label: "Channel" },
          self: { id: "self", label: "Self" },
        },
        "notifications",
      ).slice(-3),
    ).toEqual(["department", "channel", "self"]);
  });

  it.each([
    ["loading", "Loading settings"],
    ["empty", "No settings are available"],
    ["filtered-empty", "No matching settings sections"],
    ["permission-limited", "Access is unavailable"],
    ["not-found", "Page unavailable"],
    ["validation", "The setting could not be validated"],
    ["conflict", "The server setting has changed"],
    ["stale-version", "The displayed setting is stale"],
    ["rate-limited", "Too many requests"],
    ["integration-error", "The settings service is unavailable"],
    ["offline", "You are offline"],
    ["disabled", "The settings module is disabled"],
    ["submitting", "Saving setting"],
  ] as const)("renders the %s state", (kind, text) => {
    render(<SettingsPage locale="en" scope={scope} state={{ kind }} />);
    expect(screen.getByText(text)).toBeInTheDocument();
  });

  it("renders English and Arabic success with bidi scope and no fake form", () => {
    const { rerender } = render(
      <SettingsPage
        locale="en"
        permissions={new Set([Permission.NotificationRead])}
        scope={scope}
        state={{ kind: "success" }}
      />,
    );
    expect(
      screen.getByRole("heading", { name: "Settings" }),
    ).toBeInTheDocument();
    expect(screen.getByText("Kitchen").tagName).toBe("BDI");
    expect(
      screen.getByRole("heading", { name: "Profile, language & session" }),
    ).toBeInTheDocument();
    rerender(
      <SettingsPage locale="ar" scope={scope} state={{ kind: "success" }} />,
    );
    expect(
      screen.getByRole("heading", { name: "الإعدادات" }),
    ).toBeInTheDocument();
  });

  it("exposes simulator controls only after backend role and permission resolution", () => {
    const { rerender } = render(
      <SettingsPage locale="en" scope={scope} state={{ kind: "success" }} />,
    );
    expect(
      screen.queryByRole("heading", { name: "Development simulator" }),
    ).toBeNull();
    rerender(
      <SettingsPage
        locale="en"
        scope={scope}
        state={{ kind: "success" }}
        devControlsAvailable
        devManifest={{
          seedVersion: "flyway-v202",
          resetGeneration: 2,
          aliases: [],
          brandCodes: [],
        }}
        onDevAction={() => undefined}
      />,
    );
    expect(screen.getByRole("button", { name: "Run outbox" })).toBeEnabled();
    expect(screen.getByText("flyway-v202").tagName).toBe("BDI");
  });

  it("renders authoritative degraded provider health and non-secret configuration", () => {
    render(
      <SettingsPage
        locale="en"
        scope={scope}
        state={{ kind: "success" }}
        permissions={new Set([Permission.IntegrationRead])}
        health={{
          status: "DEGRADED",
          environment: "dev",
          checkedAt: "2026-08-23T12:00:00Z",
          failedOutboxEvents: 1,
          deadLetterEvents: 0,
          failedInboxEvents: 0,
          providers: [
            {
              providerId: "p1",
              code: "MAIL",
              status: "DEGRADED",
              activeAccounts: 1,
              errorAccounts: 0,
            },
          ],
        }}
        integrationConfiguration={{
          providers: [
            {
              id: "p1",
              code: "MAIL",
              nameEn: "Mail",
              nameAr: "البريد",
              type: "MESSAGING",
              status: "ACTIVE",
            },
          ],
          accounts: [
            {
              id: "a1",
              providerId: "p1",
              displayName: "Local mail",
              externalAccountId: "mail-local",
              credentialConfigured: true,
              status: "ACTIVE",
            },
          ],
        }}
      />,
    );
    expect(screen.getByText("Overall status:").parentElement).toHaveTextContent(
      "DEGRADED",
    );
    expect(
      screen.getByText(/Secrets and tokens are never displayed/),
    ).toBeInTheDocument();
    expect(screen.queryByText(/secret:\/\//i)).toBeNull();
  });

  it("declares responsive and sensitive-data boundaries", () => {
    expect(settingsDisplayPolicy).toMatchObject({
      equivalentFieldsAndActions: true,
      hoverOnlyBehavior: false,
      minimumTouchTarget: 44,
      identifiers: "bdi",
      timeZone: "Asia/Riyadh",
      currency: "backend-code-and-exact-value-only",
    });
    expect(settingsPrivacyPolicy).toMatchObject({
      secretsVisible: false,
      rawTokensVisible: false,
      productionCredentialsVisible: false,
      sensitiveValuesInUrl: false,
      sensitivePersistentStorage: false,
      logs: false,
      analytics: false,
    });
  });
});
