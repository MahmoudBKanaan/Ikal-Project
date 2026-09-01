import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import { AuthPolicyPage } from "./AuthPolicyPage";

describe("IFM-40 authentication policy display", () => {
  it("shows the canonical issuer, dev MFA policy, provider health, and no secrets", () => {
    const { container } = render(
      <AuthPolicyPage
        locale="en"
        policy={{
          environment: "dev",
          issuer: "http://localhost:18080/realms/ikal-dev",
          mfaRequired: false,
          mfaDisabledReason: "dev-profile",
          identityProvider: "keycloak",
          productionHardeningRequired: true,
        }}
        policyFailed={false}
        identityHealth={{
          status: "UP",
          provider: "keycloak",
          mfaRequired: false,
          mfaDisabledReason: "dev-profile",
          checkedAt: "2026-08-23T12:00:00Z",
        }}
        identityHealthFailed={false}
      />,
    );

    expect(
      screen.getByText("http://localhost:18080/realms/ikal-dev").tagName,
    ).toBe("BDI");
    expect(screen.getByText("dev-profile")).toBeInTheDocument();
    expect(screen.getByText(/^UP/u)).toBeInTheDocument();
    expect(screen.getByText("Provider online")).toBeInTheDocument();
    expect(
      screen.getByRole("heading", { name: "Policy overview" }),
    ).toBeVisible();
    expect(
      screen.getByRole("heading", { name: "Authentication controls" }),
    ).toBeVisible();
    expect(
      screen.getByRole("heading", { name: "Identity health" }),
    ).toBeVisible();
    expect(container.querySelectorAll(".auth-policy-card")).toHaveLength(2);
    expect(screen.queryByText(/secret|token|password/iu)).toBeNull();
  });
});
