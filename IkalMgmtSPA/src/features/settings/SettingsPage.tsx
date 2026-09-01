import { useState } from "react";
import { Link } from "react-router-dom";
import { requestConfirmation } from "@shared/ui/confirmation-flow";
import type { CurrentScope } from "@shared/scope/current-scope";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { PageMeta } from "@shared/ui/PageMeta";
import type { OrganizationUnit } from "@features/organization/model";
import type {
  DevControlCommand,
  DevSeedManifest,
  IntegrationConfigurationViewModel,
  IntegrationHealthViewModel,
  NotificationTemplateViewModel,
  OutletKitchenPrinterInput,
  OutletKitchenPrinterViewModel,
  RuntimeCapabilitiesViewModel,
} from "./api";
import {
  settingsSections,
  settingsSectionAccess,
  type SettingsSectionCode,
  type SettingsState,
} from "./model";

const labels: Record<SettingsSectionCode, readonly [string, string]> = {
  profile: ["الملف واللغة والجلسة", "Profile, language & session"],
  company: ["الشركة", "Company"],
  notifications: ["الإشعارات", "Notifications"],
  identity: ["الهوية والمصادقة", "Identity & authentication"],
  providerHealth: ["صحة المزودين", "Provider health"],
  integrations: ["إعدادات التكامل", "Integration configuration"],
  printers: ["طابعة الفرع الافتراضية", "Default outlet printer"],
};

export function SettingsPage({
  locale,
  scope,
  permissions = new Set<string>(),
  state = { kind: "disabled" },
  session = null,
  notifications = [],
  company = null,
  capabilities = null,
  health = null,
  integrationConfiguration = null,
  departments = [],
  costCentres = [],
  onRevokeAll,
  onActivateDepartment,
  onDeactivateDepartment,
  onActivateCostCentre,
  onDeactivateCostCentre,
  devManifest = null,
  devControlsAvailable = false,
  onDevAction,
  printer = null,
  onSavePrinter,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly permissions?: ReadonlySet<string>;
  readonly state?: SettingsState;
  readonly session?: CurrentUserSession | null;
  readonly notifications?: readonly NotificationTemplateViewModel[];
  readonly company?: Record<string, unknown> | null;
  readonly capabilities?: RuntimeCapabilitiesViewModel | null;
  readonly health?: IntegrationHealthViewModel | null;
  readonly integrationConfiguration?: IntegrationConfigurationViewModel | null;
  readonly departments?: readonly OrganizationUnit[];
  readonly costCentres?: readonly OrganizationUnit[];
  readonly onRevokeAll?: (() => void) | undefined;
  readonly onActivateDepartment?: ((id: string) => void) | undefined;
  readonly onDeactivateDepartment?: ((id: string) => void) | undefined;
  readonly onActivateCostCentre?: ((id: string) => void) | undefined;
  readonly onDeactivateCostCentre?: ((id: string) => void) | undefined;
  readonly devManifest?: DevSeedManifest | null;
  readonly devControlsAvailable?: boolean;
  readonly onDevAction?: ((command: DevControlCommand) => void) | undefined;
  readonly printer?: OutletKitchenPrinterViewModel | null;
  readonly onSavePrinter?:
    ((input: OutletKitchenPrinterInput) => void) | undefined;
}) {
  const ar = locale === "ar";
  const [provider, setProvider] = useState("all");
  const [faultMode, setFaultMode] = useState<
    "FAIL" | "TIMEOUT" | "DEAD_LETTER"
  >("FAIL");
  const [messageId, setMessageId] = useState("");
  const [seconds, setSeconds] = useState("3600");
  const secondsValue = Number(seconds);
  const validSeconds =
    Number.isInteger(secondsValue) &&
    secondsValue >= 1 &&
    secondsValue <= 31_536_000;
  const validProvider = /^[A-Za-z][A-Za-z0-9_.:-]{0,119}$/u.test(provider);
  const validMessageId =
    /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu.test(
      messageId,
    );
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
              const permitted = settingsSectionAccess(
                item.code,
                permissions,
              ).mayRead;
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
                    <>
                      <dl>
                        <dt>{ar ? "معرّف المستخدم" : "User ID"}</dt>
                        <dd>
                          <bdi>{session.userId}</bdi>
                        </dd>
                        <dt>{ar ? "حالة الحساب" : "Account status"}</dt>
                        <dd>{session.status}</dd>
                        <dt>{ar ? "اللغة" : "Language"}</dt>
                        <dd>{ar ? "العربية" : "English"}</dd>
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
                      <button
                        disabled={onRevokeAll === undefined}
                        onClick={() => {
                          void (async () => {
                            if (
                              await requestConfirmation(
                                ar
                                  ? "إنهاء جميع الجلسات؟"
                                  : "Revoke all sessions?",
                              )
                            )
                              onRevokeAll?.();
                          })();
                        }}
                        type="button"
                      >
                        {ar ? "إنهاء جميع الجلسات" : "Revoke all sessions"}
                      </button>
                    </>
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
                  {item.code === "printers" && visible ? (
                    scope.outlet === null ? (
                      <p>
                        {ar
                          ? "اختر نطاق فرع لضبط طابعة الفواتير الحرارية الافتراضية الخاصة به."
                          : "Select an outlet scope to configure its default thermal bill printer."}
                      </p>
                    ) : (
                      <form
                        key={`${printer?.id ?? "new"}:${String(printer?.version ?? 0)}`}
                        onSubmit={(event) => {
                          event.preventDefault();
                          const data = new FormData(event.currentTarget);
                          onSavePrinter?.({
                            displayName: formText(data.get("displayName")),
                            host: formText(data.get("host")),
                            port: Number(data.get("port")),
                            enabled: data.get("enabled") === "on",
                            version: printer?.version ?? 0,
                          });
                        }}
                      >
                        <p>
                          {ar ? "الفرع" : "Outlet"}:{" "}
                          <bdi>{scope.outlet.label}</bdi>
                        </p>
                        <p>
                          {ar
                            ? "تُرسل فواتير الطلبات وتذاكر المطبخ تلقائيًا إلى طابعة الشبكة هذه."
                            : "Customer bills and kitchen tickets are sent automatically to this network printer."}
                        </p>
                        <label>
                          {ar ? "اسم الطابعة" : "Printer name"}
                          <input
                            defaultValue={
                              printer?.displayName ?? "Default thermal printer"
                            }
                            maxLength={120}
                            name="displayName"
                            required
                          />
                        </label>
                        <label>
                          {ar ? "عنوان الشبكة" : "Network host"}
                          <input
                            defaultValue={printer?.host ?? ""}
                            maxLength={253}
                            name="host"
                            pattern="[A-Za-z0-9][A-Za-z0-9.-]{0,252}"
                            placeholder="192.168.1.50"
                            required
                          />
                        </label>
                        <label>
                          {ar ? "منفذ الطابعة" : "Printer port"}
                          <input
                            defaultValue={printer?.port ?? 9100}
                            max={65535}
                            min={1}
                            name="port"
                            required
                            type="number"
                          />
                        </label>
                        <label>
                          <input
                            defaultChecked={printer?.enabled ?? true}
                            name="enabled"
                            type="checkbox"
                          />
                          {ar
                            ? "تفعيل الطباعة التلقائية"
                            : "Enable automatic printing"}
                        </label>
                        <button
                          disabled={onSavePrinter === undefined}
                          type="submit"
                        >
                          {ar ? "حفظ إعداد الطابعة" : "Save printer setting"}
                        </button>
                      </form>
                    )
                  ) : null}
                  {item.code === "company" && visible ? (
                    company === null ? (
                      <p>
                        {ar
                          ? "تعذر تحميل إعدادات الشركة."
                          : "Company settings could not be loaded."}
                      </p>
                    ) : (
                      <dl>
                        <dt>{ar ? "الاسم" : "Name"}</dt>
                        <dd>
                          {displayText(company["nameEn"] ?? company["nameAr"])}
                        </dd>
                        <dt>{ar ? "الحالة" : "Status"}</dt>
                        <dd>{displayText(company["status"])}</dd>
                      </dl>
                    )
                  ) : null}
                  {item.code === "company" && visible ? (
                    <>
                      <h3>{ar ? "الأقسام" : "Departments"}</h3>
                      {organizationUnits(
                        ar,
                        departments,
                        onActivateDepartment,
                        onDeactivateDepartment,
                      )}
                      <h3>{ar ? "مراكز التكلفة" : "Cost centres"}</h3>
                      {organizationUnits(
                        ar,
                        costCentres,
                        onActivateCostCentre,
                        onDeactivateCostCentre,
                      )}
                    </>
                  ) : null}
                  {item.code === "identity" && visible ? (
                    <>
                      <dl>
                        <dt>{ar ? "جهة الإصدار" : "OIDC issuer"}</dt>
                        <dd>
                          <bdi>
                            {capabilities?.environmentIssuer ??
                              (ar ? "غير متاح" : "Unavailable")}
                          </bdi>
                        </dd>
                        <dt>{ar ? "الوحدات المتاحة" : "Available modules"}</dt>
                        <dd>{capabilities?.availableModules.length ?? 0}</dd>
                      </dl>
                      <Link to="/settings/security/authentication">
                        {ar
                          ? "عرض سياسة المصادقة"
                          : "View authentication policy"}
                      </Link>
                    </>
                  ) : null}
                  {item.code === "providerHealth" && visible ? (
                    health === null ? (
                      <p>
                        {ar
                          ? "صحة المزود غير متاحة."
                          : "Provider health is unavailable."}
                      </p>
                    ) : (
                      <>
                        <p role="status">
                          {ar ? "الحالة العامة" : "Overall status"}:{" "}
                          <strong>{health.status}</strong>
                        </p>
                        <ul>
                          {health.providers.map((provider) => (
                            <li key={provider.providerId}>
                              <bdi>{provider.code}</bdi> — {provider.status} —{" "}
                              {provider.activeAccounts}{" "}
                              {ar ? "حسابات نشطة" : "active accounts"}
                            </li>
                          ))}
                        </ul>
                      </>
                    )
                  ) : null}
                  {item.code === "integrations" && visible ? (
                    integrationConfiguration === null ? (
                      <p>
                        {ar
                          ? "إعدادات التكامل غير متاحة."
                          : "Integration configuration is unavailable."}
                      </p>
                    ) : (
                      <>
                        <p>
                          {ar
                            ? "لا يتم عرض الأسرار أو الرموز."
                            : "Secrets and tokens are never displayed."}
                        </p>
                        <ul>
                          {integrationConfiguration.providers.map(
                            (provider) => (
                              <li key={provider.id}>
                                <strong>
                                  {ar ? provider.nameAr : provider.nameEn}
                                </strong>{" "}
                                <bdi>{provider.code}</bdi> — {provider.type} —{" "}
                                {provider.status}
                              </li>
                            ),
                          )}
                        </ul>
                        <ul>
                          {integrationConfiguration.accounts.map((account) => (
                            <li key={account.id}>
                              {account.displayName} —{" "}
                              <bdi>{account.externalAccountId}</bdi> —{" "}
                              {account.status} —{" "}
                              {account.credentialConfigured
                                ? ar
                                  ? "بيانات الاعتماد مضبوطة"
                                  : "credential configured"
                                : ar
                                  ? "غير مضبوطة"
                                  : "not configured"}
                            </li>
                          ))}
                        </ul>
                      </>
                    )
                  ) : null}
                </article>
              );
            })}
          </div>
          {devControlsAvailable ? (
            <article aria-labelledby="dev-controls-title">
              <h2 id="dev-controls-title">
                {ar ? "أدوات محاكاة التطوير" : "Development simulator"}
              </h2>
              {devManifest ? (
                <p>
                  <bdi>{devManifest.seedVersion}</bdi> —{" "}
                  {ar ? "جيل إعادة الضبط" : "reset generation"}:{" "}
                  {devManifest.resetGeneration} — {devManifest.aliases.length}{" "}
                  {ar ? "حسابات" : "accounts"}
                </p>
              ) : (
                <p>
                  {ar
                    ? "بيان البذور غير متاح."
                    : "Seed manifest is unavailable."}
                </p>
              )}
              <div>
                <label>
                  {ar ? "المزود" : "Provider"}
                  <input
                    value={provider}
                    onChange={(event) => {
                      setProvider(event.target.value);
                    }}
                  />
                </label>
                <label>
                  {ar ? "الثواني" : "Seconds"}
                  <input
                    inputMode="numeric"
                    value={seconds}
                    onChange={(event) => {
                      setSeconds(event.target.value);
                    }}
                  />
                </label>
                <label>
                  {ar ? "نوع العطل" : "Fault mode"}
                  <select
                    value={faultMode}
                    onChange={(event) => {
                      setFaultMode(
                        event.target.value as
                          "FAIL" | "TIMEOUT" | "DEAD_LETTER",
                      );
                    }}
                  >
                    <option value="FAIL">FAIL</option>
                    <option value="TIMEOUT">TIMEOUT</option>
                    <option value="DEAD_LETTER">DEAD_LETTER</option>
                  </select>
                </label>
                <label>
                  {ar ? "معرّف الرسالة" : "Message ID"}
                  <input
                    value={messageId}
                    onChange={(event) => {
                      setMessageId(event.target.value);
                    }}
                  />
                </label>
                <button
                  disabled={!onDevAction}
                  onClick={() => {
                    onDevAction?.({ action: "outbox" });
                  }}
                  type="button"
                >
                  {ar ? "تشغيل الصادر" : "Run outbox"}
                </button>
                <button
                  disabled={!onDevAction || !validSeconds}
                  onClick={() => {
                    onDevAction?.({
                      action: "advance",
                      seconds: secondsValue,
                    });
                  }}
                  type="button"
                >
                  {ar ? "تقديم الوقت" : "Advance time"}
                </button>
                <button
                  disabled={!onDevAction || !validProvider}
                  onClick={() => {
                    onDevAction?.({
                      action: "fault",
                      provider,
                      mode: faultMode,
                      remainingCalls: 1,
                      reason: "Settings simulator failure",
                    });
                  }}
                  type="button"
                >
                  {ar ? "محاكاة فشل المزود" : "Fail next provider call"}
                </button>
                <button
                  disabled={!onDevAction || !validProvider}
                  onClick={() => {
                    onDevAction?.({
                      action: "clear-faults",
                      ...(provider === "all" ? {} : { provider }),
                    });
                  }}
                  type="button"
                >
                  {ar ? "مسح أعطال المزود" : "Clear provider faults"}
                </button>
                <button
                  disabled={!onDevAction || !validMessageId}
                  onClick={() => {
                    onDevAction?.({
                      action: "deliver-message",
                      messageId,
                    });
                  }}
                  type="button"
                >
                  {ar ? "تسليم الرسالة" : "Deliver message"}
                </button>
                <button
                  disabled={!onDevAction || !validMessageId}
                  onClick={() => {
                    onDevAction?.({
                      action: "fail-message",
                      messageId,
                      reason: "Settings simulator failure",
                    });
                  }}
                  type="button"
                >
                  {ar ? "إفشال الرسالة" : "Fail message"}
                </button>
                <button
                  disabled={!onDevAction}
                  onClick={() => {
                    void (async () => {
                      if (
                        await requestConfirmation(
                          ar
                            ? "إعادة ضبط بيئة التطوير؟"
                            : "Reset the development environment?",
                        )
                      )
                        onDevAction?.({ action: "reset" });
                    })();
                  }}
                  type="button"
                >
                  {ar ? "إعادة ضبط البيئة" : "Reset environment"}
                </button>
              </div>
            </article>
          ) : null}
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

function formText(value: FormDataEntryValue | null): string {
  return typeof value === "string" ? value.trim() : "";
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

function organizationUnits(
  ar: boolean,
  units: readonly OrganizationUnit[],
  onActivate?: (id: string) => void,
  onDeactivate?: (id: string) => void,
) {
  if (units.length === 0) {
    return <p>{ar ? "لا توجد سجلات تنظيمية." : "No organization records."}</p>;
  }
  return (
    <ul>
      {units.map((unit) => (
        <li key={unit.id}>
          <strong>{ar ? unit.name.ar : unit.name.en}</strong>{" "}
          <bdi>{unit.code}</bdi> — {unit.status}
          {unit.status === "INACTIVE" && onActivate ? (
            <button
              type="button"
              onClick={() => {
                void (async () => {
                  if (await requestConfirmation("Activate?"))
                    onActivate(unit.id);
                })();
              }}
            >
              {ar ? "تفعيل" : "Activate"}
            </button>
          ) : null}
          {unit.status === "ACTIVE" && onDeactivate ? (
            <button
              type="button"
              onClick={() => {
                void (async () => {
                  if (await requestConfirmation("Deactivate?"))
                    onDeactivate(unit.id);
                })();
              }}
            >
              {ar ? "إيقاف" : "Deactivate"}
            </button>
          ) : null}
        </li>
      ))}
    </ul>
  );
}

function displayText(value: unknown): string {
  return typeof value === "string" || typeof value === "number"
    ? String(value)
    : "";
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
