import { type SyntheticEvent, useEffect, useState } from "react";

import {
  HttpTransportError,
  type TransportFailureKind,
} from "@shared/api/client/transport-state";
import { PageMeta } from "@shared/ui/PageMeta";
import { adaptOtpChallenge, type OtpChallengeViewModel } from "./model";
import { OtpCodeInput } from "./OtpCodeInput";

export interface OtpPageProps {
  readonly locale: "ar" | "en";
  readonly requestChallenge: (phone: string) => Promise<unknown>;
  readonly verifyChallenge: (
    verificationId: string,
    otp: string,
  ) => Promise<void>;
}

export function OtpPage({
  locale,
  requestChallenge,
  verifyChallenge,
}: OtpPageProps) {
  const [challenge, setChallenge] = useState<OtpChallengeViewModel | null>(
    null,
  );
  const [submitting, setSubmitting] = useState(false);
  const [failure, setFailure] = useState<
    TransportFailureKind | "validation" | null
  >(null);
  const [complete, setComplete] = useState(false);
  const [retryAt, setRetryAt] = useState<string | null>(null);
  const [clock, setClock] = useState(0);
  const [otpResetVersion, setOtpResetVersion] = useState(0);
  const ar = locale === "ar";
  const retryMilliseconds =
    retryAt === null ? 0 : Math.max(0, Date.parse(retryAt) - clock);
  const waiting = retryMilliseconds > 0;

  useEffect(() => {
    if (retryAt === null) return;
    const timer = window.setInterval(() => {
      setClock(Date.now());
    }, 1000);
    return () => {
      window.clearInterval(timer);
    };
  }, [retryAt]);

  useEffect(() => {
    if (challenge === null) return;
    const delay = Math.max(0, Date.parse(challenge.expiresAt) - Date.now());
    const timer = window.setTimeout(
      () => {
        setChallenge(null);
        setOtpResetVersion((version) => version + 1);
      },
      Math.min(delay, 2_147_000_000),
    );
    return () => {
      window.clearTimeout(timer);
    };
  }, [challenge]);

  async function submit(event: SyntheticEvent<HTMLFormElement>) {
    event.preventDefault();
    if (submitting) return;
    const form = event.currentTarget;
    setFailure(null);
    setSubmitting(true);
    try {
      if (challenge === null) {
        const phone = normalizeSaudiMobile(inputValue(form, "phone"));
        if (phone === null) {
          setFailure("validation");
          return;
        }
        setChallenge(adaptOtpChallenge(await requestChallenge(phone)));
      } else {
        const otp = inputValue(form, "otp");
        if (!/^\d{6}$/u.test(otp)) {
          setFailure("validation");
          return;
        }
        await verifyChallenge(challenge.verificationId, otp);
        setComplete(true);
        form.reset();
      }
    } catch (error) {
      clearValue(form, "otp");
      setOtpResetVersion((version) => version + 1);
      if (error instanceof HttpTransportError) {
        setClock(Date.now());
        setRetryAt(error.state.retryAt);
      }
      setFailure(
        error instanceof HttpTransportError
          ? error.state.kind
          : "contract-error",
      );
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <article className="login-card">
      <PageMeta
        breadcrumbs={[ar ? "التحقق عبر واتساب" : "WhatsApp verification"]}
        title={ar ? "التحقق عبر واتساب" : "WhatsApp OTP"}
      />
      <h1>{ar ? "التحقق عبر واتساب" : "WhatsApp verification"}</h1>
      <p>
        {ar
          ? "هذه القناة لا تفعّل دخول الإدارة المميز حتى اعتماد سياسة المصادقة متعددة العوامل."
          : "This channel cannot activate privileged management access until the MFA policy is approved."}
      </p>
      {failure ? <p role="alert">{otpFailure(locale, failure)}</p> : null}
      {waiting ? (
        <p role="status">
          {ar ? "يمكن إعادة المحاولة بعد " : "Try again in "}
          {Math.ceil(retryMilliseconds / 1000)}
          {ar ? " ثانية." : " seconds."}
        </p>
      ) : null}
      {complete ? (
        <p role="status">{ar ? "تم التحقق." : "Verification completed."}</p>
      ) : (
        <form noValidate onSubmit={(event) => void submit(event)}>
          {challenge === null ? (
            <>
              <label htmlFor="otp-phone">
                {ar ? "رقم الجوال السعودي" : "Saudi mobile"}
              </label>
              <input dir="ltr" id="otp-phone" name="phone" />
            </>
          ) : (
            <>
              {challenge.maskedDestination ? (
                <p>
                  {ar ? "أُرسل الرمز إلى " : "Code sent to "}
                  <bdi dir="ltr">{challenge.maskedDestination}</bdi>
                </p>
              ) : null}
              {challenge.attemptsRemaining !== null ? (
                <p role="status">
                  {ar
                    ? `المحاولات المتبقية: ${String(challenge.attemptsRemaining)}`
                    : `${String(challenge.attemptsRemaining)} attempts remaining.`}
                </p>
              ) : null}
              <p>
                {ar ? "تنتهي صلاحية الرمز: " : "Code expires: "}
                <time dateTime={challenge.expiresAt}>
                  {new Intl.DateTimeFormat(locale, {
                    dateStyle: "medium",
                    timeStyle: "short",
                    timeZone: "Asia/Riyadh",
                  }).format(new Date(challenge.expiresAt))}
                </time>
              </p>
              <OtpCodeInput
                disabled={submitting || waiting}
                key={otpResetVersion}
                label={ar ? "رمز التحقق" : "OTP code"}
              />
            </>
          )}
          <button disabled={submitting || waiting} type="submit">
            {submitting
              ? ar
                ? "جارٍ الإرسال…"
                : "Submitting…"
              : challenge === null
                ? ar
                  ? "إرسال الرمز"
                  : "Send code"
                : ar
                  ? "تحقق"
                  : "Verify"}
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

function clearValue(form: HTMLFormElement, name: string): void {
  const control = form.elements.namedItem(name);
  if (control instanceof HTMLInputElement) control.value = "";
}

function normalizeSaudiMobile(value: string): string | null {
  const normalized = value.replace(/[\s()-]/gu, "");
  if (/^\+9665\d{8}$/u.test(normalized)) return normalized;
  return /^05\d{8}$/u.test(normalized) ? `+966${normalized.slice(1)}` : null;
}

function otpFailure(
  locale: "ar" | "en",
  failure: TransportFailureKind | "validation",
): string {
  const ar = locale === "ar";
  switch (failure) {
    case "validation":
      return ar ? "تحقق من القيمة المدخلة." : "Check the entered value.";
    case "permission-denied":
    case "not-found-or-concealed":
      return ar ? "التحقق غير متاح." : "Verification is unavailable.";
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
        ? "خدمة التحقق غير متاحة حالياً."
        : "The verification service is currently unavailable.";
  }
}
