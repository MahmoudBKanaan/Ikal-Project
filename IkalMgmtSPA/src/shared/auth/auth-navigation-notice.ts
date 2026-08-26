import { navigateTo } from "@routes/navigation";

const noticeKey = "password-reset-complete";

export function navigateToLoginAfterPasswordReset(): void {
  navigateTo("/auth/login", { state: { authNotice: noticeKey } });
}

export function isPasswordResetNotice(state: unknown): boolean {
  return (
    typeof state === "object" &&
    state !== null &&
    (state as Record<string, unknown>)["authNotice"] === noticeKey
  );
}
