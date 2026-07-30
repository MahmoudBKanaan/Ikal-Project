const noticeKey = "password-reset-complete";

export function navigateToLoginAfterPasswordReset(): void {
  window.history.pushState({ authNotice: noticeKey }, "", "/auth/login");
  window.dispatchEvent(new PopStateEvent("popstate"));
}

export function consumePasswordResetNotice(): boolean {
  const state: unknown = window.history.state;
  const matched =
    typeof state === "object" &&
    state !== null &&
    (state as Record<string, unknown>)["authNotice"] === noticeKey;
  if (matched) window.history.replaceState(null, "", window.location.href);
  return matched;
}
