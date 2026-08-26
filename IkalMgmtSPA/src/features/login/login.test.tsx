import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";

import { LoginPage } from "./LoginPage";

describe("OIDC login page", () => {
  it("starts authorization without collecting credentials or OTP", async () => {
    const beginAuthorization = vi.fn().mockResolvedValue(undefined);
    render(<LoginPage beginAuthorization={beginAuthorization} locale="en" />);

    expect(screen.queryByLabelText(/password/iu)).not.toBeInTheDocument();
    expect(screen.queryByRole("textbox")).not.toBeInTheDocument();
    await userEvent.click(
      screen.getByRole("button", { name: "Continue to sign in" }),
    );
    expect(beginAuthorization).toHaveBeenCalledOnce();
    expect(
      screen.getByRole("button", { name: "Continue to sign in" }),
    ).toBeEnabled();
  });

  it.each([
    ["mfa-required", "Multi-factor authentication is required."],
    ["account-disabled", "This account is disabled."],
    ["revoked-session", "Your session was revoked."],
    ["authentication-error", "Authentication failed."],
  ] as const)("renders the %s authentication state", (state, message) => {
    render(
      <LoginPage beginAuthorization={vi.fn()} locale="en" state={state} />,
    );
    expect(
      screen.getByText((content) => content.includes(message)),
    ).toBeInTheDocument();
  });
});
