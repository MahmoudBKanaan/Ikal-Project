import { useState } from "react";

import { translate } from "@shared/localization/messages";
import { PageMeta } from "@shared/ui/PageMeta";

export type AuthenticationPageState =
  | "ready"
  | "authorization-in-progress"
  | "mfa-required"
  | "account-disabled"
  | "revoked-session"
  | "password-reset-complete"
  | "authentication-error";

export interface LoginPageProps {
  readonly locale: "ar" | "en";
  readonly beginAuthorization: () => Promise<void>;
  readonly localLogin?: (email: string, password: string) => Promise<void>;
  readonly state?: AuthenticationPageState;
}

export function LoginPage({
  locale,
  beginAuthorization,
  localLogin,
  state = "ready",
}: LoginPageProps) {
  const [submitting, setSubmitting] = useState(false);
  const [failed, setFailed] = useState(false);
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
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
            : state === "password-reset-complete"
              ? locale === "ar"
                ? "تم تحديث كلمة المرور. يمكنك تسجيل الدخول."
                : "Password updated. You can sign in."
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
      if (localLogin) {
        await localLogin(email, password);
        setPassword("");
      } else await beginAuthorization();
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
    <article
      aria-labelledby="management-sign-in-title"
      className="login-card login-card--management"
    >
      <PageMeta
        breadcrumbs={[translate(locale, "auth.login.breadcrumb")]}
        title={translate(locale, "auth.login.title")}
      />
      <span aria-hidden="true" className="login-card__security-icon">
        <svg viewBox="0 0 24 24">
          <path d="M7 10V8a5 5 0 0 1 10 0v2" />
          <path d="M6 10h12v10H6z" />
          <path d="M12 14v2" />
        </svg>
      </span>
      <header className="login-card__heading">
        <span>{locale === "ar" ? "وصول آمن" : "Secure access"}</span>
        <h1 id="management-sign-in-title">
          {translate(locale, "auth.login.title")}
        </h1>
        <p>
          {locale === "ar"
            ? "استخدم حساب إيكال الداخلي عبر تسجيل الدخول الآمن."
            : "Use your Ikal internal account through secure sign-in."}
        </p>
      </header>
      {status ? (
        <p
          aria-live="polite"
          className="login-card__status"
          data-error={failed || state === "authentication-error" || undefined}
          role={failed ? "alert" : "status"}
        >
          {status}
        </p>
      ) : null}
      {localLogin ? (
        <form
          onSubmit={(event) => {
            event.preventDefault();
            void start();
          }}
        >
          <label htmlFor="demo-email">
            {locale === "ar" ? "البريد الإلكتروني" : "Email"}
          </label>
          <input
            id="demo-email"
            type="email"
            autoComplete="username"
            required
            value={email}
            onChange={(event) => {
              setEmail(event.target.value);
            }}
            disabled={submitting}
          />
          <label htmlFor="demo-password">
            {locale === "ar" ? "كلمة المرور" : "Password"}
          </label>
          <input
            id="demo-password"
            type="password"
            autoComplete="current-password"
            required
            value={password}
            onChange={(event) => {
              setPassword(event.target.value);
            }}
            disabled={submitting}
          />
          <button
            className="login-card__primary-action"
            type="submit"
            disabled={submitting}
          >
            {locale === "ar" ? "تسجيل الدخول" : "Sign in"}
          </button>
        </form>
      ) : (
        <button
          className="login-card__primary-action"
          disabled={submitting || state === "authorization-in-progress"}
          onClick={() => void start()}
          type="button"
        >
          <span>
            {submitting
              ? locale === "ar"
                ? "جارٍ بدء تسجيل الدخول…"
                : "Starting sign-in…"
              : locale === "ar"
                ? "المتابعة إلى تسجيل الدخول"
                : "Continue to sign in"}
          </span>
          <span aria-hidden="true" className="login-card__action-icon">
            {locale === "ar" ? "←" : "→"}
          </span>
        </button>
      )}
      <footer className="login-card__security-note">
        <span aria-hidden="true">✓</span>
        <p>
          {localLogin
            ? locale === "ar"
              ? "حساب العرض التجريبي"
              : "Demo account"
            : locale === "ar"
              ? "لن تطلب هذه الصفحة كلمة المرور أو رمز OTP."
              : "This page never asks for a password or OTP."}
        </p>
      </footer>
    </article>
  );
}
