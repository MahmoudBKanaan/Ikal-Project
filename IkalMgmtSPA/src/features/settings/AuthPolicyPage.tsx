import type { ReactNode } from "react";
import { PageMeta } from "@shared/ui/PageMeta";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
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
    <section className="auth-policy-page" aria-labelledby="auth-policy-title">
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "الإعدادات", "سياسة المصادقة"]
            : ["Home", "Settings", "Authentication policy"]
        }
        title={ar ? "سياسة المصادقة" : "Authentication policy"}
      />
      <header className="auth-policy-header">
        <span className="auth-policy-header__icon" aria-hidden="true">
          <svg viewBox="0 0 24 24">
            <path d="M12 3 4.5 6v5.3c0 4.7 3.1 8.3 7.5 9.7 4.4-1.4 7.5-5 7.5-9.7V6L12 3Z" />
            <path d="m8.8 12 2 2 4.5-4.5" />
          </svg>
        </span>
        <div className="auth-policy-header__copy">
          <span>{ar ? "الأمان والهوية" : "Security and identity"}</span>
          <h1 id="auth-policy-title">
            {ar ? "سياسة المصادقة" : "Authentication policy"}
          </h1>
          <p>
            {ar
              ? "راجع إعدادات مزود الهوية ومتطلبات المصادقة وحالة جاهزية البيئة."
              : "Review identity-provider settings, authentication requirements, and environment readiness."}
          </p>
        </div>
        {identityHealth ? (
          <span
            className="auth-policy-header__health"
            data-status={identityHealth.status}
          >
            <span aria-hidden="true" />
            {getHealthSummary(identityHealth.status, ar)}
          </span>
        ) : null}
      </header>
      {policyFailed ? (
        <StateCard kind="error">
          <p role="alert">
            {ar
              ? "تعذر تحميل سياسة المصادقة بأمان."
              : "Authentication policy could not be loaded safely."}
          </p>
        </StateCard>
      ) : policy === null ? (
        <StateCard kind="loading">
          <p role="status">{ar ? "جارٍ التحميل" : "Loading"}</p>
        </StateCard>
      ) : (
        <div className="auth-policy-layout">
          <section className="auth-policy-card auth-policy-card--overview">
            <CardHeading
              icon="◇"
              title={ar ? "نظرة عامة على السياسة" : "Policy overview"}
              description={
                ar
                  ? "الإعدادات الفعلية التي يطبقها الخادم لهذه البيئة."
                  : "The effective settings enforced by the server for this environment."
              }
            />
            <dl className="auth-policy-facts">
              <PolicyFact label={ar ? "البيئة" : "Environment"} icon="◈">
                <bdi>{policy.environment}</bdi>
              </PolicyFact>
              <PolicyFact
                label={ar ? "مزود الهوية" : "Identity provider"}
                icon="◎"
              >
                <bdi>{policy.identityProvider}</bdi>
              </PolicyFact>
              <PolicyFact label={ar ? "المُصدر" : "Issuer"} icon="↗" wide>
                <bdi className="auth-policy-issuer">{policy.issuer}</bdi>
              </PolicyFact>
            </dl>
          </section>

          <section className="auth-policy-card auth-policy-card--controls">
            <CardHeading
              icon="✓"
              title={ar ? "ضوابط المصادقة" : "Authentication controls"}
              description={
                ar
                  ? "متطلبات الوصول الحالية وضوابط الانتقال إلى الإنتاج."
                  : "Current access requirements and production-readiness controls."
              }
            />
            <dl className="auth-policy-facts auth-policy-facts--controls">
              <PolicyFact
                label={ar ? "المصادقة متعددة العوامل" : "MFA"}
                icon="✦"
              >
                <span
                  className="auth-policy-value-chip"
                  data-active={policy.mfaRequired}
                >
                  {policy.mfaRequired
                    ? ar
                      ? "مطلوبة"
                      : "required"
                    : ar
                      ? "معطلة في ملف التطوير"
                      : "disabled by development profile"}
                </span>
              </PolicyFact>
              <PolicyFact
                label={ar ? "سبب التعطيل" : "Disabled reason"}
                icon="i"
              >
                <bdi>{policy.mfaDisabledReason ?? "—"}</bdi>
              </PolicyFact>
              <PolicyFact
                label={ar ? "تقوية الإنتاج" : "Production hardening"}
                icon="△"
                wide
              >
                <span
                  className="auth-policy-value-chip"
                  data-warning={policy.productionHardeningRequired}
                >
                  {policy.productionHardeningRequired
                    ? ar
                      ? "مطلوبة قبل الإنتاج"
                      : "required before production"
                    : ar
                      ? "مطبقة"
                      : "applied"}
                </span>
              </PolicyFact>
            </dl>
          </section>
        </div>
      )}
      {identityHealth ? (
        <section className="auth-policy-health-card">
          <CardHeading
            icon="●"
            title={ar ? "صحة الهوية" : "Identity health"}
            description={
              ar
                ? "آخر حالة معروفة لاتصال مزود الهوية."
                : "Latest known connectivity state for the identity provider."
            }
          />
          <div className="auth-policy-health-card__summary">
            <span
              className="auth-policy-health-card__status"
              data-status={identityHealth.status}
            >
              <span aria-hidden="true" />
              {operationalValueLabel(identityHealth.status, ar)}
            </span>
            <div>
              <span>{ar ? "المزود" : "Provider"}</span>
              <bdi>{identityHealth.provider}</bdi>
            </div>
            <div>
              <span>{ar ? "آخر تحقق" : "Last checked"}</span>
              <bdi>{identityHealth.checkedAt ?? "—"}</bdi>
            </div>
          </div>
        </section>
      ) : identityHealthFailed ? (
        <StateCard kind="error">
          <p role="alert">
            {ar
              ? "تعذر التحقق من صحة مزود الهوية."
              : "Identity-provider health could not be verified."}
          </p>
        </StateCard>
      ) : null}
    </section>
  );
}

function CardHeading({
  icon,
  title,
  description,
}: {
  readonly icon: string;
  readonly title: string;
  readonly description: string;
}) {
  return (
    <header className="auth-policy-card__heading">
      <span aria-hidden="true">{icon}</span>
      <div>
        <h2>{title}</h2>
        <p>{description}</p>
      </div>
    </header>
  );
}

function PolicyFact({
  label,
  icon,
  wide = false,
  children,
}: {
  readonly label: string;
  readonly icon: string;
  readonly wide?: boolean;
  readonly children: ReactNode;
}) {
  return (
    <div className="auth-policy-fact" data-wide={wide || undefined}>
      <dt>
        <span aria-hidden="true">{icon}</span>
        {label}
      </dt>
      <dd>{children}</dd>
    </div>
  );
}

function StateCard({
  kind,
  children,
}: {
  readonly kind: "loading" | "error";
  readonly children: ReactNode;
}) {
  return (
    <div className="auth-policy-state-card" data-kind={kind}>
      <span aria-hidden="true">{kind === "loading" ? "◌" : "!"}</span>
      {children}
    </div>
  );
}

export default AuthPolicyPage;

function getHealthSummary(status: string, ar: boolean) {
  if (status === "UP") {
    return ar ? "المزود متصل" : "Provider online";
  }
  if (status === "DEGRADED") {
    return ar ? "أداء المزود متراجع" : "Provider degraded";
  }
  return ar ? "المزود غير متاح" : "Provider unavailable";
}
