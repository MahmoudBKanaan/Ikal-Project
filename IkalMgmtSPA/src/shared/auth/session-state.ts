import type { LoginResponse, CurrentUserSession } from "./auth-contracts";

export type AuthenticationDisposition =
  | "authenticated"
  | "password-reset-required"
  | "mfa-required"
  | "disabled"
  | "expired"
  | "terminal-session-failure"
  | "scope-revoked";

export function loginDisposition(
  login: LoginResponse,
): AuthenticationDisposition {
  if (login.passwordResetRequired) return "password-reset-required";
  if (login.mfaRequired) return "mfa-required";
  return "authenticated";
}

export function sessionDisposition(
  session: CurrentUserSession,
  requiredScope?: { readonly type: string; readonly resourceId: string },
): AuthenticationDisposition {
  if (session.status === "DISABLED") return "disabled";
  if (
    requiredScope !== undefined &&
    !session.resolvedScopes.some(
      (scope) =>
        scope.type === requiredScope.type &&
        scope.resourceId === requiredScope.resourceId,
    )
  ) {
    return "scope-revoked";
  }
  return "authenticated";
}

export function terminalFailureFromCode(
  code: string,
): AuthenticationDisposition {
  return code === "auth.credentials_expired"
    ? "expired"
    : "terminal-session-failure";
}
