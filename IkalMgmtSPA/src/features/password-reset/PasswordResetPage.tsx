import { type SyntheticEvent, useRef, useState } from "react";

import {
  HttpTransportError,
  type TransportFailureKind,
} from "@shared/api/client/transport-state";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import { validateForm } from "@shared/forms/schema";
import {
  adaptPasswordResetConfirmed,
  adaptPasswordResetRequested,
  passwordResetConfirmSchema,
  passwordResetRequestSchema,
  type PasswordResetViewModel,
} from "./model";

export interface PasswordResetPageProps {
  readonly locale: "ar" | "en";
  readonly requestReset: (identifier: string) => Promise<boolean>;
  readonly confirmReset: (
    email: string,
    token: string,
    newPassword: string,
  ) => Promise<boolean>;
  readonly onCompleted?: () => void;
}

export function PasswordResetPage({
  locale,
  requestReset,
  confirmReset,
  onCompleted,
}: PasswordResetPageProps) {
  const [view, setView] = useState<PasswordResetViewModel>({
    stage: "identify",
    neutralMessage: true,
  });
  const token = useRef("");
  const email = useRef("");
  const [submitting, setSubmitting] = useState(false);
  const [failure, setFailure] = useState<
    | TransportFailureKind
    | "validation"
    | "password-mismatch"
    | "token-invalid-or-expired"
    | "token-used"
    | null
  >(null);
  const ar = locale === "ar";

  async function submit(event: SyntheticEvent<HTMLFormElement>) {
    event.preventDefault();
    if (submitting) return;
    const form = event.currentTarget;
    setFailure(null);
    setSubmitting(true);
    try {
      if (view.stage === "identify") {
        const identifier = inputValue(form, "identifier").trim();
        const validation = validateForm(passwordResetRequestSchema, {
          email: identifier,
        });
        const validatedEmail = validation.values["email"];
        if (!validation.success || typeof validatedEmail !== "string") {
          setFailure("validation");
          return;
        }
        email.current = validatedEmail;
        setView(adaptPasswordResetRequested(await requestReset(email.current)));
      } else if (view.stage === "receipt") {
        const receipt = inputValue(form, "resetToken");
        if (!receipt) {
          setFailure("validation");
          return;
        }
        token.current = receipt;
        setView({ stage: "new-password", neutralMessage: true });
      } else if (view.stage === "new-password") {
        const password = inputValue(form, "newPassword");
        const confirmation = inputValue(form, "confirmPassword");
        const validation = validateForm(passwordResetConfirmSchema, {
          email: email.current,
          token: token.current,
          newPassword: password,
        });
        if (!validation.success || !confirmation) {
          setFailure("validation");
          return;
        }
        // Client-side confirmation is a UX check; the backend performs all secret validation.
        // eslint-disable-next-line security/detect-possible-timing-attacks
        if (password !== confirmation) {
          setFailure("password-mismatch");
          return;
        }
        setView(
          adaptPasswordResetConfirmed(
            await confirmReset(email.current, token.current, password),
          ),
        );
        token.current = "";
        email.current = "";
        onCompleted?.();
      }
      form.reset();
    } catch (error) {
      token.current = "";
      clearSecret(form, "resetToken");
      clearSecret(form, "newPassword");
      clearSecret(form, "confirmPassword");
      setFailure(
        error instanceof HttpTransportError
          ? classifyResetFailure(error)
          : "contract-error",
      );
    } finally {
      setSubmitting(false);
    }
  }

  function back() {
    token.current = "";
    if (view.stage === "receipt") email.current = "";
    setFailure(null);
    setView({
      stage: view.stage === "new-password" ? "receipt" : "identify",
      neutralMessage: true,
    });
  }

  return (
    <article className="login-card">
      <PageMeta
        breadcrumbs={[ar ? "إعادة تعيين كلمة المرور" : "Password reset"]}
        title={ar ? "إعادة تعيين كلمة المرور" : "Password reset"}
      />
      <h1>{ar ? "إعادة تعيين كلمة المرور" : "Password reset"}</h1>
      {failure ? (
        <p role="alert">{resetFailureMessage(locale, failure)}</p>
      ) : null}
      {view.stage === "completed" ? (
        <>
          <p role="status">
            {ar
              ? "تم تحديث كلمة المرور. يمكنك تسجيل الدخول."
              : "Password updated. You can sign in."}
          </p>
          <SpaLink href="/auth/login">
            {ar ? "تسجيل الدخول" : "Sign in"}
          </SpaLink>
        </>
      ) : (
        <form noValidate onSubmit={(event) => void submit(event)}>
          {view.stage === "identify" ? (
            <>
              <label htmlFor="reset-identifier">
                {ar ? "البريد الإلكتروني" : "Email address"}
              </label>
              <input dir="ltr" id="reset-identifier" name="identifier" />
            </>
          ) : view.stage === "receipt" ? (
            <>
              <p>
                {ar
                  ? "إذا كان الحساب مؤهلاً، فاستخدم رمز الاستعادة المرسل إليك."
                  : "If the account is eligible, use the recovery token sent to you."}
              </p>
              <label htmlFor="reset-token">
                {ar ? "رمز الاستعادة" : "Recovery token"}
              </label>
              <input
                autoComplete="one-time-code"
                id="reset-token"
                key="reset-token"
                name="resetToken"
                type="password"
              />
            </>
          ) : (
            <>
              <p>
                {ar
                  ? "سيتم التحقق من سياسة كلمة المرور بواسطة الخادم."
                  : "The server will enforce the password policy."}
              </p>
              <label htmlFor="reset-password">
                {ar ? "كلمة المرور الجديدة" : "New password"}
              </label>
              <input
                autoComplete="new-password"
                id="reset-password"
                key="new-password"
                name="newPassword"
                minLength={8}
                maxLength={1024}
                type="password"
              />
              <label htmlFor="reset-confirm-password">
                {ar ? "تأكيد كلمة المرور" : "Confirm password"}
              </label>
              <input
                autoComplete="new-password"
                id="reset-confirm-password"
                key="confirm-password"
                name="confirmPassword"
                minLength={8}
                maxLength={1024}
                type="password"
              />
            </>
          )}
          {view.stage !== "identify" ? (
            <button onClick={back} type="button">
              {ar ? "رجوع" : "Back"}
            </button>
          ) : null}
          <button disabled={submitting} type="submit">
            {submitting
              ? ar
                ? "جارٍ الإرسال…"
                : "Submitting…"
              : view.stage === "identify"
                ? ar
                  ? "إرسال تعليمات الاستعادة"
                  : "Send recovery instructions"
                : view.stage === "receipt"
                  ? ar
                    ? "متابعة"
                    : "Continue"
                  : ar
                    ? "تحديث كلمة المرور"
                    : "Update password"}
          </button>
        </form>
      )}
    </article>
  );
}

function inputValue(form: HTMLFormElement, name: string): string {
  const control = form.elements.namedItem(name);
  return control instanceof HTMLInputElement ? control.value : "";
}

function clearSecret(form: HTMLFormElement, name: string): void {
  const control = form.elements.namedItem(name);
  if (control instanceof HTMLInputElement) control.value = "";
}

function resetFailureMessage(
  locale: "ar" | "en",
  failure:
    | TransportFailureKind
    | "validation"
    | "password-mismatch"
    | "token-invalid-or-expired"
    | "token-used",
): string {
  const ar = locale === "ar";
  switch (failure) {
    case "validation":
      return ar ? "تحقق من الحقول المطلوبة." : "Check the required fields.";
    case "password-mismatch":
      return ar ? "كلمتا المرور غير متطابقتين." : "Passwords do not match.";
    case "token-invalid-or-expired":
      return ar
        ? "رمز الاستعادة غير صالح أو منتهي الصلاحية."
        : "The recovery token is invalid or expired.";
    case "token-used":
      return ar
        ? "تم استخدام رمز الاستعادة أو إعادة تعيين كلمة المرور مسبقاً."
        : "The recovery token was consumed or the password was already reset.";
    case "permission-denied":
    case "not-found-or-concealed":
      return ar ? "طلب الاستعادة غير متاح." : "Recovery is unavailable.";
    case "rate-limited":
      return ar ? "محاولات كثيرة. انتظر." : "Too many attempts. Wait.";
    case "offline":
    case "timeout":
      return ar ? "لا يوجد اتصال." : "No connection.";
    case "unauthenticated":
    case "conflict":
    case "server-error":
    case "cancelled":
    case "contract-error":
      return ar
        ? "خدمة الاستعادة غير متاحة حالياً."
        : "The recovery service is currently unavailable.";
  }
}

function classifyResetFailure(
  error: HttpTransportError,
): TransportFailureKind | "token-invalid-or-expired" | "token-used" {
  switch (error.state.apiError?.code) {
    case "security.password.reset.invalid":
    case "security.password.reset.expired":
      return "token-invalid-or-expired";
    case "security.password.reset.used":
    case "security.password.reset.reused":
      return "token-used";
    case undefined:
      return error.state.kind;
    default:
      return error.state.kind;
  }
}
