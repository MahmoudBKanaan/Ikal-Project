import type { CurrentScope } from "@shared/scope/current-scope";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { PageMeta } from "@shared/ui/PageMeta";
import type { NotificationTemplateViewModel } from "./api";
import {
  settingsSections,
  type SettingsSectionCode,
  type SettingsState,
} from "./model";

const labels: Record<SettingsSectionCode, readonly [string, string]> = {
  profile: ["الملف الشخصي", "Profile"],
  notifications: ["الإشعارات", "Notifications"],
  sessions: ["الجلسات", "Sessions"],
  company: ["إعدادات الشركة", "Company settings"],
};

export function SettingsPage({
  locale,
  scope,
  permissions = new Set<string>(),
  state = { kind: "disabled" },
  session = null,
  notifications = [],
  onRevokeAll,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly permissions?: ReadonlySet<string>;
  readonly state?: SettingsState;
  readonly session?: CurrentUserSession | null;
  readonly notifications?: readonly NotificationTemplateViewModel[];
  readonly onRevokeAll?: () => void;
}) {
  const ar = locale === "ar";
  return (
    <section aria-labelledby="settings-title" className="settings-page">
      <PageMeta
        breadcrumbs={ar ? ["الرئيسية", "الإعدادات"] : ["Home", "Settings"]}
        title={ar ? "الإعدادات" : "Settings"}
      />
      <h1 id="settings-title">{ar ? "الإعدادات" : "Settings"}</h1>
      {state.kind === "success" ? (
        <>
          <p>
            {ar ? "النطاق النشط" : "Active scope"}:{" "}
            <bdi>
              {scope.kitchen?.label ??
                scope.outlet?.label ??
                scope.brand?.label ??
                scope.legalEntity?.label ??
                scope.company?.label ??
                (ar ? "غير محدد" : "Not selected")}
            </bdi>
          </p>
          <div className="settings-grid">
            {settingsSections.map((item) => {
              const permitted =
                item.readPermission === null ||
                permissions.has(item.readPermission);
              const visible = item.enabled && permitted;
              const [arabic, english] = labels[item.code];
              return (
                <article
                  aria-labelledby={`settings-${item.code}`}
                  key={item.code}
                >
                  <h2 id={`settings-${item.code}`}>{ar ? arabic : english}</h2>
                  <p>
                    {visible
                      ? ar
                        ? "القسم متاح وفق العقد والصلاحية الحالية."
                        : "Available under the current contract and permission."
                      : ar
                        ? "غير متاح وفق العقد أو الصلاحية الحالية."
                        : "Unavailable under the current contract or permission."}
                  </p>
                  {item.code === "profile" && visible && session !== null ? (
                    <dl>
                      <dt>{ar ? "معرّف المستخدم" : "User ID"}</dt>
                      <dd>
                        <bdi>{session.userId}</bdi>
                      </dd>
                      <dt>{ar ? "معرّف الشركة" : "Company ID"}</dt>
                      <dd>
                        <bdi>{session.ikalCompanyId}</bdi>
                      </dd>
                      <dt>{ar ? "حالة الحساب" : "Account status"}</dt>
                      <dd>{session.status}</dd>
                      <dt>{ar ? "التحقق متعدد العوامل" : "MFA"}</dt>
                      <dd>
                        {session.mfaEnabled
                          ? ar
                            ? "مفعّل"
                            : "Enabled"
                          : ar
                            ? "غير مفعّل"
                            : "Disabled"}
                      </dd>
                    </dl>
                  ) : null}
                  {item.code === "notifications" && visible ? (
                    notifications.length === 0 ? (
                      <p>
                        {ar
                          ? "لا توجد قوالب إشعارات."
                          : "No notification templates."}
                      </p>
                    ) : (
                      <ul>
                        {notifications.map((template) => (
                          <li key={template.id}>
                            <bdi>{template.code}</bdi>
                            {" — "}
                            {ar ? template.titleAr : template.titleEn}
                            {" — "}
                            {template.channel}
                            {" — "}
                            {template.status}
                          </li>
                        ))}
                      </ul>
                    )
                  ) : null}
                  {item.code === "sessions" && visible ? (
                    <button
                      disabled={onRevokeAll === undefined}
                      onClick={() => {
                        if (
                          window.confirm(
                            ar ? "إنهاء جميع الجلسات؟" : "Revoke all sessions?",
                          )
                        )
                          onRevokeAll?.();
                      }}
                      type="button"
                    >
                      {ar ? "إنهاء جميع الجلسات" : "Revoke all sessions"}
                    </button>
                  ) : null}
                </article>
              );
            })}
          </div>
        </>
      ) : (
        <p
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          aria-live="polite"
          role={isError(state.kind) ? "alert" : "status"}
        >
          {stateMessage(state.kind, ar)}
        </p>
      )}
    </section>
  );
}

function stateMessage(
  kind: Exclude<SettingsState["kind"], "success">,
  ar: boolean,
) {
  const messages = {
    loading: ["جارٍ تحميل الإعدادات", "Loading settings"],
    empty: ["لا توجد إعدادات متاحة", "No settings are available"],
    "filtered-empty": ["لا توجد أقسام مطابقة", "No matching settings sections"],
    "permission-limited": ["الوصول غير متاح", "Access is unavailable"],
    "not-found": ["الصفحة غير متاحة", "Page unavailable"],
    validation: [
      "تعذر التحقق من الإعداد",
      "The setting could not be validated",
    ],
    conflict: ["تغير الإعداد على الخادم", "The server setting has changed"],
    "stale-version": ["الإعداد المعروض قديم", "The displayed setting is stale"],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": [
      "خدمة الإعدادات غير متاحة",
      "The settings service is unavailable",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["وحدة الإعدادات غير مفعّلة", "The settings module is disabled"],
    submitting: ["جارٍ حفظ الإعداد", "Saving setting"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function isError(kind: Exclude<SettingsState["kind"], "success">) {
  return [
    "not-found",
    "validation",
    "conflict",
    "stale-version",
    "rate-limited",
    "integration-error",
    "offline",
  ].includes(kind);
}

export default SettingsPage;
