/**
 * The initial OIDC session probe intentionally uses prompt=none. An anonymous
 * browser therefore returns login_required, which should reach the interactive
 * login page without waiting for the authenticated application bootstrap.
 */
export function oidcCallbackRecoveryPath(requestUrl: string): string | null {
  const callback = new URL(requestUrl);
  return callback.searchParams.get("error") === "login_required"
    ? "/auth/login"
    : null;
}
