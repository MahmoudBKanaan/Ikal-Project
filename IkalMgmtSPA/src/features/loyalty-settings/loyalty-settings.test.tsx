import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { LoyaltySettingsPage } from "./LoyaltySettingsPage";
import {
  loyaltyAuthorityPolicy,
  loyaltyContractStatus,
  loyaltySettingsQueryKey,
  mayActivateLoyaltySettings,
  mayRenderLoyaltyConfiguration,
  mayShowLoyaltyDemoUnavailableState,
  type LoyaltySettingsState,
} from "./model";

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

describe("Loyalty Settings quarantine", () => {
  it("keys any future read by every scope dimension", () => {
    expect(loyaltySettingsQueryKey(scope)).toEqual([
      "loyalty",
      "settings",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
    ]);
  });

  it("cannot activate unless every post-MVP gate passes", () => {
    expect(loyaltyContractStatus).toEqual({
      backendModule: "QUARANTINED_POST_MVP",
      permissionCodesDefined: false,
      managementOpenApiDefined: false,
      settingsProjectionDefined: false,
    });
    expect(
      mayActivateLoyaltySettings({
        featureFlag: true,
        productDecisionApproved: false,
        backendModuleActive: false,
        permissionsDefined: false,
        openApiAvailable: false,
      }),
    ).toBe(false);
    expect(
      mayActivateLoyaltySettings({
        featureFlag: true,
        productDecisionApproved: true,
        backendModuleActive: true,
        permissionsDefined: true,
        openApiAvailable: true,
      }),
    ).toBe(true);
  });

  it("exposes no invented model, permission, balance, or action", () => {
    render(<LoyaltySettingsPage locale="en" scope={scope} />);
    expect(screen.queryByRole("form")).not.toBeInTheDocument();
    expect(screen.queryByRole("button")).not.toBeInTheDocument();
    expect(screen.queryByRole("textbox")).not.toBeInTheDocument();
    expect(
      screen.getByText(/No management contracts or permissions/u),
    ).toBeInTheDocument();
  });

  it("keeps loyalty rules, points, eligibility, and success server-authoritative", () => {
    expect(loyaltyAuthorityPolicy).toEqual({
      browserCalculatesPoints: false,
      browserCalculatesEligibility: false,
      browserDefinesRules: false,
      successStateAvailable: false,
      permissionNamesMayBeInferred: false,
      restrictedConfigurationRequiresApprovedPermissions: true,
      restrictedConfigurationRequiresDualControl: true,
    });
  });

  it("fails closed until permissions and dual control are both approved", () => {
    expect(
      mayRenderLoyaltyConfiguration({
        moduleActivated: true,
        effectivePermissionGranted: true,
        dualControlPolicyApproved: false,
        openApiAvailable: true,
      }),
    ).toBe(false);
    expect(
      mayRenderLoyaltyConfiguration({
        moduleActivated: true,
        effectivePermissionGranted: true,
        dualControlPolicyApproved: true,
        openApiAvailable: true,
      }),
    ).toBe(true);
  });

  it("permits the explicit unavailable state only in flagged non-production demos", () => {
    expect(
      mayShowLoyaltyDemoUnavailableState({
        production: true,
        demoFlag: true,
      }),
    ).toBe(false);
    expect(
      mayShowLoyaltyDemoUnavailableState({
        production: false,
        demoFlag: false,
      }),
    ).toBe(false);
    expect(
      mayShowLoyaltyDemoUnavailableState({
        production: false,
        demoFlag: true,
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
    "integration-error",
    "offline",
    "disabled",
    "submitting",
  ] satisfies readonly LoyaltySettingsState[])(
    "renders the %s contract-safe state in English and Arabic",
    (state) => {
      const { rerender } = render(
        <LoyaltySettingsPage locale="en" scope={scope} state={state} />,
      );
      expect(
        screen.getByRole(
          state === "validation" || state === "integration-error"
            ? "alert"
            : "status",
        ),
      ).toBeInTheDocument();
      expect(screen.queryByText("brand")).not.toBeInTheDocument();
      rerender(<LoyaltySettingsPage locale="ar" scope={scope} state={state} />);
      expect(
        screen.getByRole("heading", { name: "إعدادات الولاء" }),
      ).toBeInTheDocument();
    },
  );
});
