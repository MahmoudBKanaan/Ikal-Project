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
  onAuthenticated?: (session: CurrentUserSession) => void,
): Promise<BootstrapDisposition> {
  const internal = requireInternalLogin(login);
  if (internal.passwordResetRequired) return "password-reset-required";
  if (internal.mfaRequired) return "mfa-required";
  const session = (await loadSession()).data;
  const resolved = sessionDisposition(session);
  if (resolved === "disabled") return "disabled";
  onAuthenticated?.(session);
  return "authenticated";
}
