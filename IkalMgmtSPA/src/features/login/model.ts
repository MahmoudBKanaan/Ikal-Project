import type { LoginResponse } from "@shared/auth/auth-contracts";

export type LoginNextStep =
  | "management-session"
  | "mfa-challenge"
  | "otp-requested"
  | "account-disabled"
  | "password-reset";

export interface LoginViewModel {
  readonly nextStep: LoginNextStep;
}

export function dispositionToLoginViewModel(
  disposition:
    "authenticated" | "password-reset-required" | "mfa-required" | "disabled",
): LoginViewModel {
  return Object.freeze({
    nextStep:
      disposition === "authenticated"
        ? "management-session"
        : disposition === "password-reset-required"
          ? "password-reset"
          : disposition === "mfa-required"
            ? "mfa-challenge"
            : "account-disabled",
  });
}

export type LoginIdentifier =
  | { readonly kind: "email"; readonly value: string }
  | { readonly kind: "saudi-mobile"; readonly value: string };

export function parseLoginIdentifier(value: string): LoginIdentifier | null {
  const normalized = value.trim();
  if (/^[^\s@]+@[^\s@]+\.[^\s@]+$/u.test(normalized)) {
    return Object.freeze({ kind: "email", value: normalized });
  }
  const digits = normalized.replace(/[\s()-]/gu, "");
  if (/^\+9665\d{8}$/u.test(digits)) {
    return Object.freeze({ kind: "saudi-mobile", value: digits });
  }
  if (/^05\d{8}$/u.test(digits)) {
    return Object.freeze({
      kind: "saudi-mobile",
      value: `+966${digits.slice(1)}`,
    });
  }
  return null;
}

export function adaptLoginResponse(response: LoginResponse): LoginViewModel {
  return Object.freeze({
    nextStep: response.passwordResetRequired
      ? "password-reset"
      : response.mfaRequired
        ? "mfa-challenge"
        : "management-session",
  });
}
