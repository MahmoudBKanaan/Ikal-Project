import { PageMeta } from "@shared/ui/PageMeta";
import type {
  AuthenticationPolicyViewModel,
  IdentityProviderHealthViewModel,
} from "./auth-policy-model";

export function AuthPolicyPage({
  locale,
  policy,
  identityHealth,
  policyFailed = false,
  identityHealthFailed = false,
}: {
  readonly locale: "ar" | "en";
  readonly policy: AuthenticationPolicyViewModel | null;
  readonly identityHealth: IdentityProviderHealthViewModel | null;
  readonly policyFailed?: boolean;
  readonly identityHealthFailed?: boolean;
}) {
  const ar = locale === "ar";
  return (
    <section aria-labelledby="auth-policy-title">
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "الإعدادات", "سياسة المصادقة"]
            : ["Home", "Settings", "Authentication policy"]
        }
        title={ar ? "سياسة المصادقة" : "Authentication policy"}
      />
      <h1 id="auth-policy-title">
        {ar ? "سياسة المصادقة" : "Authentication policy"}
      </h1>
      {policyFailed ? (
        <p role="alert">
          {ar
            ? "تعذر تحميل سياسة المصادقة بأمان."
            : "Authentication policy could not be loaded safely."}
        </p>
      ) : policy === null ? (
        <p role="status">{ar ? "جارٍ التحميل" : "Loading"}</p>
      ) : (
        <dl>
          <div>
            <dt>{ar ? "البيئة" : "Environment"}</dt>
            <dd>
              <bdi>{policy.environment}</bdi>
            </dd>
          </div>
          <div>
            <dt>{ar ? "المُصدر" : "Issuer"}</dt>
            <dd>
              <bdi>{policy.issuer}</bdi>
            </dd>
          </div>
          <div>
            <dt>{ar ? "المصادقة متعددة العوامل" : "MFA"}</dt>
            <dd>
              {policy.mfaRequired
                ? ar
                  ? "مطلوبة"
                  : "required"
                : ar
                  ? "معطلة في ملف التطوير"
                  : "disabled by development profile"}
            </dd>
          </div>
          <div>
            <dt>{ar ? "سبب التعطيل" : "Disabled reason"}</dt>
            <dd>
              <bdi>{policy.mfaDisabledReason ?? "—"}</bdi>
            </dd>
          </div>
          <div>
            <dt>{ar ? "مزود الهوية" : "Identity provider"}</dt>
            <dd>
              <bdi>{policy.identityProvider}</bdi>
            </dd>
          </div>
          <div>
            <dt>{ar ? "تقوية الإنتاج" : "Production hardening"}</dt>
            <dd>
              {policy.productionHardeningRequired
                ? ar
                  ? "مطلوبة قبل الإنتاج"
                  : "required before production"
                : ar
                  ? "مطبقة"
                  : "applied"}
            </dd>
          </div>
        </dl>
      )}
      {identityHealth ? (
        <section>
          <h2>{ar ? "صحة الهوية" : "Identity health"}</h2>
          <p>
            {identityHealth.status} — {identityHealth.provider}
          </p>
        </section>
      ) : identityHealthFailed ? (
        <p role="alert">
          {ar
            ? "تعذر التحقق من صحة مزود الهوية."
            : "Identity-provider health could not be verified."}
        </p>
      ) : null}
    </section>
  );
}

export default AuthPolicyPage;
