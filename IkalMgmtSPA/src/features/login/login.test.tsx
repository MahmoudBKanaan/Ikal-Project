import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";

import { HttpTransportError } from "@shared/api/client/transport-state";
import { LoginPage } from "./LoginPage";
import { adaptLoginResponse } from "./model";

const internalLogin = {
  userId: "user-1",
  ikalCompanyId: "company-1",
  userType: "INTERNAL" as const,
  mfaRequired: false,
  passwordResetRequired: false,
};

describe("login adapter", () => {
  it("maps only workflow disposition into the view model", () => {
    expect(adaptLoginResponse(internalLogin)).toEqual({
      nextStep: "management-session",
    });
    expect(adaptLoginResponse({ ...internalLogin, mfaRequired: true })).toEqual(
      { nextStep: "mfa-challenge" },
    );
  });
});

describe("login page", () => {
  const requestSaudiMobileOtp = vi.fn();

  it("submits accessible fields and clears the password", async () => {
    const user = userEvent.setup();
    const login = vi.fn().mockResolvedValue(adaptLoginResponse(internalLogin));
    render(
      <LoginPage
        locale="en"
        login={login}
        requestSaudiMobileOtp={requestSaudiMobileOtp}
      />,
    );
    await user.type(
      screen.getByLabelText("Email or Saudi mobile"),
      "admin@example.com",
    );
    await user.type(screen.getByLabelText("Password"), "not-persisted");
    await user.click(screen.getByRole("button", { name: "Sign in" }));
    expect(login).toHaveBeenCalledWith("admin@example.com", "not-persisted");
    expect(await screen.findByRole("status")).toHaveTextContent(
      "Loading your management session",
    );
    expect(screen.getByLabelText("Password")).toHaveValue("");
  });

  it("announces local validation without sending empty credentials", async () => {
    const user = userEvent.setup();
    const login = vi.fn();
    render(
      <LoginPage
        locale="en"
        login={login}
        requestSaudiMobileOtp={requestSaudiMobileOtp}
      />,
    );
    await user.click(screen.getByRole("button", { name: "Sign in" }));
    expect(screen.getByRole("alert")).toHaveTextContent("Check the value");
    expect(login).not.toHaveBeenCalled();
  });

  it("uses the shared rate-limit state", async () => {
    const user = userEvent.setup();
    const login = vi.fn().mockRejectedValue(
      new HttpTransportError({
        kind: "rate-limited",
        status: 429,
        retryAt: "2030-01-01T00:00:00Z",
        apiError: null,
        meta: null,
        supportIds: {},
      }),
    );
    render(
      <LoginPage
        locale="en"
        login={login}
        requestSaudiMobileOtp={requestSaudiMobileOtp}
      />,
    );
    await user.type(
      screen.getByLabelText("Email or Saudi mobile"),
      "admin@example.com",
    );
    await user.type(screen.getByLabelText("Password"), "secret");
    await user.click(screen.getByRole("button", { name: "Sign in" }));
    expect(await screen.findByRole("alert")).toHaveTextContent(
      "Too many attempts",
    );
  });

  it("renders Arabic labels and isolates the email direction", () => {
    render(
      <LoginPage
        locale="ar"
        login={vi.fn()}
        requestSaudiMobileOtp={requestSaudiMobileOtp}
      />,
    );
    expect(screen.getByRole("heading", { level: 1 })).toHaveTextContent(
      "تسجيل الدخول",
    );
    expect(
      screen.getByLabelText("البريد الإلكتروني أو رقم الجوال السعودي"),
    ).toHaveAttribute("dir", "ltr");
  });

  it("normalizes Saudi mobile and uses a neutral OTP challenge", async () => {
    const user = userEvent.setup();
    const requestOtp = vi.fn().mockResolvedValue({ accepted: true });
    const login = vi.fn();
    render(
      <LoginPage
        locale="en"
        login={login}
        requestSaudiMobileOtp={requestOtp}
      />,
    );
    await user.type(
      screen.getByLabelText("Email or Saudi mobile"),
      "055 123 4567",
    );
    await user.click(screen.getByRole("button", { name: "Sign in" }));
    expect(requestOtp).toHaveBeenCalledWith("+966551234567");
    expect(login).not.toHaveBeenCalled();
    expect(await screen.findByRole("status")).toHaveTextContent(
      "If the account is eligible",
    );
  });

  it("toggles password visibility and submits with Enter", async () => {
    const user = userEvent.setup();
    const login = vi.fn().mockResolvedValue(adaptLoginResponse(internalLogin));
    render(
      <LoginPage
        locale="en"
        login={login}
        requestSaudiMobileOtp={requestSaudiMobileOtp}
      />,
    );
    await user.type(
      screen.getByLabelText("Email or Saudi mobile"),
      "keyboard@example.invalid",
    );
    const password = screen.getByLabelText("Password");
    await user.type(password, "TEST_ONLY_VALUE");
    await user.click(screen.getByRole("button", { name: "Show password" }));
    expect(password).toHaveAttribute("type", "text");
    await user.click(password);
    await user.keyboard("{Enter}");
    expect(login).toHaveBeenCalledOnce();
  });

  it("preserves only the identifier after a recoverable failure", async () => {
    const user = userEvent.setup();
    const login = vi.fn().mockRejectedValue(
      new HttpTransportError({
        kind: "offline",
        status: null,
        retryAt: null,
        apiError: null,
        meta: null,
        supportIds: {},
      }),
    );
    render(
      <LoginPage
        locale="en"
        login={login}
        requestSaudiMobileOtp={requestSaudiMobileOtp}
      />,
    );
    const identifier = screen.getByLabelText("Email or Saudi mobile");
    const password = screen.getByLabelText("Password");
    await user.type(identifier, "recoverable@example.invalid");
    await user.type(password, "TEST_ONLY_VALUE");
    await user.keyboard("{Enter}");
    expect(await screen.findByRole("alert")).toHaveTextContent("No connection");
    expect(identifier).toHaveValue("recoverable@example.invalid");
    expect(password).toHaveValue("");
  });
});
