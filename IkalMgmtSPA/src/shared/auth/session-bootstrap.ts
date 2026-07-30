import type { ApiSuccess } from "@shared/api/contracts/api-response";
import {
  requireInternalLogin,
  type CurrentUserSession,
  type LoginResponse,
} from "./auth-contracts";
import { sessionDisposition } from "./session-state";

export type BootstrapDisposition =
  "authenticated" | "password-reset-required" | "mfa-required" | "disabled";

export async function bootstrapManagementSession(
  login: LoginResponse,
  loadSession: () => Promise<ApiSuccess<CurrentUserSession>>,
): Promise<BootstrapDisposition> {
  const internal = requireInternalLogin(login);
  if (internal.passwordResetRequired) return "password-reset-required";
  if (internal.mfaRequired) return "mfa-required";
  const resolved = sessionDisposition((await loadSession()).data);
  return resolved === "disabled" ? "disabled" : "authenticated";
}
