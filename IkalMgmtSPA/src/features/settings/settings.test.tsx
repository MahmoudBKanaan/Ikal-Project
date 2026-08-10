import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { SettingsPage } from "./SettingsPage";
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
    expect(settingsSections).toHaveLength(4);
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
        new Set(["notification.read", "notification.manage"]),
      ),
    ).toEqual({ mayRead: true, mayManage: true });
    expect(settingsSectionAccess("company", new Set())).toEqual({
      mayRead: false,
      mayManage: false,
    });
  });

  it("filters permissioned panels without expanding access", () => {
    const visible = visibleSettingsSections(new Set(["notification.read"]));
    expect(visible.map(({ code }) => code)).toEqual([
      "profile",
      "notifications",
      "sessions",
    ]);
    expect(visible.some(({ code }) => code === "company")).toBe(false);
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
        permissions={new Set(["notification.read"])}
        scope={scope}
        state={{ kind: "success" }}
      />,
    );
    expect(
      screen.getByRole("heading", { name: "Settings" }),
    ).toBeInTheDocument();
    expect(screen.getByText("Kitchen").tagName).toBe("BDI");
    expect(document.querySelector("form")).toBeNull();
    rerender(
      <SettingsPage locale="ar" scope={scope} state={{ kind: "success" }} />,
    );
    expect(
      screen.getByRole("heading", { name: "الإعدادات" }),
    ).toBeInTheDocument();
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
