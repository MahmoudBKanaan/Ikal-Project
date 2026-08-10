import { type SyntheticEvent, useState } from "react";

import { HttpTransportError } from "@shared/api/client/transport-state";
import { translate, type MessageKey } from "@shared/localization/messages";
import { PageMeta } from "@shared/ui/PageMeta";
import { consumePasswordResetNotice } from "@shared/auth/auth-navigation-notice";
import { SpaLink } from "@shared/ui/SpaLink";

import { parseLoginIdentifier, type LoginViewModel } from "./model";

export interface LoginPageProps {
  readonly locale: "ar" | "en";
  readonly login: (email: string, password: string) => Promise<LoginViewModel>;
  readonly requestSaudiMobileOtp: (phone: string) => Promise<unknown>;
}

export function LoginPage({
  locale,
  login,
  requestSaudiMobileOtp,
}: LoginPageProps) {
  const [submitting, setSubmitting] = useState(false);
  const [failure, setFailure] = useState<HttpTransportError | null>(null);
  const [success, setSuccess] = useState<LoginViewModel | null>(null);
  const [validationFailed, setValidationFailed] = useState(false);
  const [passwordVisible, setPasswordVisible] = useState(false);
  const [resetCompleted] = useState(consumePasswordResetNotice);

  async function submit(event: SyntheticEvent<HTMLFormElement>) {
    event.preventDefault();
    if (submitting) return;
    const form = event.currentTarget;
    const identifierControl = form.elements.namedItem("identifier");
    const passwordControl = form.elements.namedItem("password");
    const identifier =
      identifierControl instanceof HTMLInputElement
        ? parseLoginIdentifier(identifierControl.value)
        : null;
    const password =
      passwordControl instanceof HTMLInputElement ? passwordControl.value : "";
    if (!identifier || (identifier.kind === "email" && !password)) {
      setValidationFailed(true);
      return;
    }
    setValidationFailed(false);
    setSubmitting(true);
    setFailure(null);
    try {
      if (identifier.kind === "email") {
        setSuccess(await login(identifier.value, password));
      } else {
        await requestSaudiMobileOtp(identifier.value);
        setSuccess({ nextStep: "otp-requested" });
      }
      form.reset();
    } catch (error) {
      if (passwordControl instanceof HTMLInputElement)
        passwordControl.value = "";
      setFailure(
        error instanceof HttpTransportError
          ? error
          : new HttpTransportError({
              kind: "contract-error",
              status: null,
              retryAt: null,
              apiError: null,
              meta: null,
              supportIds: {},
            }),
      );
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <article className="login-card">
      <PageMeta
        breadcrumbs={[translate(locale, "auth.login.breadcrumb")]}
        title={translate(locale, "auth.login.title")}
      />
      <h1>{translate(locale, "auth.login.title")}</h1>
      <p>{translate(locale, "auth.login.description")}</p>
      {resetCompleted ? (
        <p role="status">
          {locale === "ar"
            ? "تم تحديث كلمة المرور. سجّل الدخول بكلمة المرور الجديدة."
            : "Password updated. Sign in with your new password."}
        </p>
      ) : null}
      {failure ? (
        <div aria-live="assertive" role="alert">
          {translate(locale, loginFailureKey(failure.state.kind))}
        </div>
      ) : null}
      {validationFailed ? (
        <p role="alert">{translate(locale, "validation.invalid")}</p>
      ) : null}
      {success ? (
        <div aria-live="polite" role="status">
          {translate(
            locale,
            success.nextStep === "management-session"
              ? "auth.login.success.management-session"
              : success.nextStep === "mfa-challenge"
                ? "auth.login.success.mfa-challenge"
                : success.nextStep === "otp-requested"
                  ? "auth.login.success.otp-requested"
                  : success.nextStep === "account-disabled"
                    ? "auth.login.success.account-disabled"
                    : "auth.login.success.password-reset",
          )}
        </div>
      ) : null}
      <form noValidate onSubmit={(event) => void submit(event)}>
        <label htmlFor="login-identifier">
          {translate(locale, "auth.login.identifier")}
        </label>
        <input
          autoComplete="username"
          dir="ltr"
          disabled={submitting}
          id="login-identifier"
          inputMode="email"
          name="identifier"
          required
          type="text"
        />
        <label htmlFor="login-password">
          {translate(locale, "auth.login.password")}
        </label>
        <input
          autoComplete="current-password"
          disabled={submitting}
          id="login-password"
          name="password"
          required
          type={passwordVisible ? "text" : "password"}
        />
        <button
          aria-pressed={passwordVisible}
          onClick={() => {
            setPasswordVisible((visible) => !visible);
          }}
          type="button"
        >
          {translate(
            locale,
            passwordVisible
              ? "auth.login.hidePassword"
              : "auth.login.showPassword",
          )}
        </button>
        <label>
          <input disabled type="checkbox" />
          {translate(locale, "auth.login.rememberDevice")}
        </label>
        <p>{translate(locale, "auth.login.rememberDeviceUnavailable")}</p>
        <p>{translate(locale, "auth.login.mfaNotice")}</p>
        <SpaLink href="/auth/password-reset">
          {translate(locale, "auth.login.forgotPassword")}
        </SpaLink>
        <button disabled={submitting} type="submit">
          {submitting
            ? translate(locale, "auth.login.submitting")
            : translate(locale, "auth.login.submit")}
        </button>
      </form>
    </article>
  );
}

function loginFailureKey(
  kind: HttpTransportError["state"]["kind"],
): MessageKey {
  switch (kind) {
    case "unauthenticated":
      return "auth.login.error.credentials";
    case "permission-denied":
    case "not-found-or-concealed":
      return "auth.login.error.unavailable";
    case "rate-limited":
      return "auth.login.error.rateLimited";
    case "offline":
    case "timeout":
      return "auth.login.error.offline";
    case "conflict":
    case "validation":
    case "server-error":
    case "cancelled":
    case "contract-error":
      return "auth.login.error.server";
  }
}
