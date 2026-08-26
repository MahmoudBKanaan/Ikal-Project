import { useState } from "react";

import { translate } from "@shared/localization/messages";
import { PageMeta } from "@shared/ui/PageMeta";

export type AuthenticationPageState =
  | "ready"
  | "authorization-in-progress"
  | "mfa-required"
  | "account-disabled"
  | "revoked-session"
  | "authentication-error";

export interface LoginPageProps {
  readonly locale: "ar" | "en";
  readonly beginAuthorization: () => Promise<void>;
  readonly state?: AuthenticationPageState;
}

export function LoginPage({
  locale,
  beginAuthorization,
  state = "ready",
}: LoginPageProps) {
  const [submitting, setSubmitting] = useState(false);
  const [failed, setFailed] = useState(false);
  const status =
    state === "authorization-in-progress"
      ? locale === "ar"
        ? "جارٍ التحويل إلى موفر الهوية…"
        : "Redirecting to the identity provider…"
      : state === "mfa-required"
        ? locale === "ar"
          ? "يلزم إكمال المصادقة متعددة العوامل."
          : "Multi-factor authentication is required."
        : state === "account-disabled"
          ? locale === "ar"
            ? "الحساب معطّل. تواصل مع الدعم."
            : "This account is disabled. Contact support."
          : state === "revoked-session"
            ? locale === "ar"
              ? "تم إلغاء الجلسة. سجّل الدخول مجدداً."
              : "Your session was revoked. Sign in again."
            : state === "authentication-error" || failed
              ? locale === "ar"
                ? "تعذرت المصادقة. أعد المحاولة بأمان."
                : "Authentication failed. Try again safely."
              : null;

  const start = async () => {
    if (submitting) return;
    setSubmitting(true);
    setFailed(false);
    try {
      await beginAuthorization();
    } catch (error) {
      console.error(
        "OIDC authorization start failed",
        error instanceof Error ? error.message : "unknown error",
      );
      setFailed(true);
    } finally {
      // A successful browser redirect never resolves. If an unavailable adapter or
      // navigation guard does resolve/reject, do not strand the retry control.
      setSubmitting(false);
    }
  };

  return (
    <article className="login-card">
      <PageMeta
        breadcrumbs={[translate(locale, "auth.login.breadcrumb")]}
        title={translate(locale, "auth.login.title")}
      />
      <h1>{translate(locale, "auth.login.title")}</h1>
      <p>
        {locale === "ar"
          ? "استخدم حساب إيكال الداخلي عبر تسجيل الدخول الآمن."
          : "Use your Ikal internal account through secure sign-in."}
      </p>
      {status ? (
        <p aria-live="polite" role={failed ? "alert" : "status"}>
          {status}
        </p>
      ) : null}
      <button
        disabled={submitting || state === "authorization-in-progress"}
        onClick={() => void start()}
        type="button"
      >
        {submitting
          ? locale === "ar"
            ? "جارٍ بدء تسجيل الدخول…"
            : "Starting sign-in…"
          : locale === "ar"
            ? "المتابعة إلى تسجيل الدخول"
            : "Continue to sign in"}
      </button>
      <p>
        {locale === "ar"
          ? "لن تطلب هذه الصفحة كلمة المرور أو رمز OTP."
          : "This page never asks for a password or OTP."}
      </p>
    </article>
  );
}
