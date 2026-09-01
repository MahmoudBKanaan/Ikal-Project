import { requestConfirmation } from "@shared/ui/confirmation-flow";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import type { CreateRoleRequest, UpdateRoleRequest } from "./api";
import {
  groupPermissions,
  isApprovedHighRiskPermission,
  permissionChangeWarning,
  type PermissionCatalogueItem,
  type RoleDetail,
  type RolesState,
} from "./model";
import {
  arabicDomainLabel,
  arabicPermissionDescription,
  arabicResourceLabel,
} from "./permission-localization";

export function RoleWorkspace({
  locale,
  mode,
  state,
  role,
  permissions,
  mayManage = false,
  mayReadCatalogue = false,
  submitting = false,
  companyId,
  onCreate,
  onUpdate,
  onAssign,
  onRemove,
  onActivate,
  onDeactivate,
}: {
  readonly locale: "ar" | "en";
  readonly mode: "create" | "detail" | "edit";
  readonly state: RolesState["kind"];
  readonly role: RoleDetail | null;
  readonly permissions: readonly PermissionCatalogueItem[];
  readonly mayManage?: boolean;
  readonly mayReadCatalogue?: boolean;
  readonly submitting?: boolean;
  readonly companyId: string | null;
  readonly onCreate: (body: CreateRoleRequest) => Promise<void>;
  readonly onUpdate: (id: string, body: UpdateRoleRequest) => Promise<void>;
  readonly onAssign: (roleId: string, permissionId: string) => Promise<void>;
  readonly onRemove: (roleId: string, permissionId: string) => Promise<void>;
  readonly onActivate: (id: string) => Promise<void>;
  readonly onDeactivate: (id: string, reason: string) => Promise<void>;
}) {
  const ar = locale === "ar";
  const title =
    mode === "create"
      ? ar
        ? "إنشاء دور"
        : "Create role"
      : mode === "edit"
        ? ar
          ? "تعديل الدور"
          : "Edit role"
        : ar
          ? "تفاصيل الدور"
          : "Role detail";
  const formText = (data: FormData, key: string) => {
    const value = data.get(key);
    return typeof value === "string" ? value.trim() : "";
  };
  const busy = state === "loading" || state === "submitting" || submitting;
  const showBlockingState = busy && (mode === "create" || role === null);
  return (
    <section
      aria-busy={busy}
      aria-labelledby="role-workspace-title"
      className="role-workspace"
    >
      <PageMeta
        breadcrumbs={
          ar ? ["الرئيسية", "الأدوار", title] : ["Home", "Roles", title]
        }
        title={title}
      />

      <SpaLink className="role-workspace__back" href="/security/roles">
        <span aria-hidden="true">←</span>
        {ar ? "كل الأدوار" : "All roles"}
      </SpaLink>

      <header className="role-workspace__hero">
        <span aria-hidden="true" className="role-workspace__hero-icon">
          <svg focusable="false" viewBox="0 0 24 24">
            <path d="M12 3 5 6v5c0 4.4 2.9 7.8 7 9.2 4.1-1.4 7-4.8 7-9.2V6l-7-3Z" />
            <circle cx="12" cy="10" r="2.1" />
            <path d="M8.7 16c.8-1.5 1.9-2.2 3.3-2.2s2.5.7 3.3 2.2" />
          </svg>
        </span>
        <div className="role-workspace__hero-copy">
          <span className="role-workspace__eyebrow">
            {ar ? "الأمان والتحكم بالوصول" : "Security and access control"}
          </span>
          <h1 id="role-workspace-title">{title}</h1>
          <p>
            {mode === "create"
              ? ar
                ? "أنشئ دوراً واضحاً ثم امنحه الصلاحيات الدقيقة التي يحتاج إليها فقط."
                : "Create a clearly named role, then grant only the exact permissions it needs."
              : mode === "edit"
                ? ar
                  ? "حدّث هوية الدور وأدر صلاحياته من كتالوج منظم حسب المجال والمورد."
                  : "Update the role identity and manage its permissions from a catalogue organized by domain and resource."
                : ar
                  ? "راجع هوية الدور وحالته والصلاحيات الممنوحة له."
                  : "Review the role identity, lifecycle status, and granted permissions."}
          </p>
        </div>
        {role ? (
          <div className="role-workspace__hero-badges">
            <span className="role-workspace__code">
              <bdi>{role.code}</bdi>
            </span>
            <span
              className="role-workspace__status"
              data-status={role.status.toLowerCase()}
            >
              <span aria-hidden="true" />
              {operationalValueLabel(role.status, ar)}
            </span>
          </div>
        ) : null}
      </header>

      <div className="role-workspace__content">
        {showBlockingState ? (
          <section
            className="role-workspace__state"
            role="status"
            aria-busy="true"
          >
            <span aria-hidden="true" className="role-workspace__spinner" />
            <div>
              <h2>{ar ? "لحظة واحدة" : "One moment"}</h2>
              <p>
                {state === "loading"
                  ? ar
                    ? "جارٍ تحميل بيانات الدور"
                    : "Loading role data"
                  : ar
                    ? "جارٍ حفظ الدور"
                    : "Saving role"}
              </p>
            </div>
          </section>
        ) : state === "not-found" && mode !== "create" ? (
          <WorkspaceMessage
            ar={ar}
            kind="error"
            text={ar ? "الصفحة غير متاحة" : "Page unavailable"}
          />
        ) : state === "permission-limited" ? (
          <WorkspaceMessage
            ar={ar}
            kind="limited"
            text={ar ? "الوصول غير متاح" : "Role access is unavailable"}
          />
        ) : mode === "create" ? (
          <form
            className="role-workspace-form"
            onSubmit={(event) => {
              event.preventDefault();
              if (!mayManage || companyId === null) return;
              const data = new FormData(event.currentTarget);
              void onCreate({
                ikalCompanyId: companyId,
                code: formText(data, "code"),
                nameEn: formText(data, "nameEn"),
                ...(formText(data, "nameAr") === ""
                  ? {}
                  : { nameAr: formText(data, "nameAr") }),
              });
            }}
          >
            <SectionHeading
              eyebrow={ar ? "هوية الدور" : "Role identity"}
              title={ar ? "المعلومات الأساسية" : "Basic information"}
              description={
                ar
                  ? "استخدم رمزاً مستقراً وأسماء واضحة تظهر للمسؤولين."
                  : "Use a stable code and clear names that administrators can recognize."
              }
              icon="identity"
            />
            {companyId === null ? (
              <p className="role-workspace-form__error" role="alert">
                {ar ? "تعذر التحقق من الدور" : "Role validation failed"}
              </p>
            ) : null}
            <div className="role-workspace-form__fields">
              <label>
                <span>{ar ? "الرمز" : "Code"}</span>
                <input name="code" required autoComplete="off" />
              </label>
              <label>
                <span>{ar ? "الاسم بالإنجليزية" : "English name"}</span>
                <input name="nameEn" required />
              </label>
              <label>
                <span>{ar ? "الاسم بالعربية" : "Arabic name"}</span>
                <input name="nameAr" />
              </label>
            </div>
            <aside className="role-workspace-form__note">
              <span aria-hidden="true">i</span>
              <p>
                {ar
                  ? "رمز الدور ثابت بعد الإنشاء. اختر رمزاً قصيراً يصف الغرض من الدور."
                  : "The role code is immutable after creation. Choose a short code that describes the role's purpose."}
              </p>
            </aside>
            <footer className="role-workspace-form__actions">
              <button
                className="role-primary-action"
                disabled={!mayManage || companyId === null}
                type="submit"
              >
                {ar ? "إنشاء الدور" : "Create role"}
              </button>
            </footer>
          </form>
        ) : role === null ? (
          <WorkspaceMessage
            ar={ar}
            kind="error"
            text={ar ? "الصفحة غير متاحة" : "Page unavailable"}
          />
        ) : (
          <>
            <section
              aria-labelledby="role-overview-title"
              className="role-overview-card"
            >
              <SectionHeading
                eyebrow={ar ? "ملخص الدور" : "Role overview"}
                title={ar ? (role.name.ar ?? role.name.en) : role.name.en}
                description={
                  ar
                    ? "مرجع سريع للهوية التقنية وحالة دورة الحياة."
                    : "A quick reference for technical identity and lifecycle status."
                }
                icon="overview"
                titleId="role-overview-title"
              />
              <dl className="role-overview-card__facts">
                <div>
                  <dt>{ar ? "الرمز" : "Code"}</dt>
                  <dd>
                    <bdi>{role.code}</bdi>
                  </dd>
                </div>
                <div>
                  <dt>{ar ? "الحالة" : "Status"}</dt>
                  <dd>{operationalValueLabel(role.status, ar)}</dd>
                </div>
                <div>
                  <dt>{ar ? "المعرّف" : "Identifier"}</dt>
                  <dd>
                    <bdi>{role.id}</bdi>
                  </dd>
                </div>
                <div>
                  <dt>{ar ? "الصلاحيات الممنوحة" : "Granted permissions"}</dt>
                  <dd>{role.permissions.length}</dd>
                </div>
              </dl>
              <div className="role-overview-card__actions">
                {mode === "detail" && mayManage ? (
                  <SpaLink
                    className="role-primary-action"
                    href={`/security/roles/${role.id}/edit`}
                  >
                    {ar ? "تعديل الدور" : "Edit role"}
                  </SpaLink>
                ) : null}
                {mayManage && role.status === "INACTIVE" ? (
                  <button
                    className="role-secondary-action"
                    type="button"
                    onClick={() => {
                      void (async () => {
                        if (
                          await requestConfirmation({
                            title: ar ? "تفعيل الدور" : "Activate role",
                            consequence: ar
                              ? "سيصبح الدور قابلاً للتعيين ويتحدث الوصول الفعلي للجلسات الحالية."
                              : "The role becomes assignable and current sessions refresh effective access.",
                          })
                        )
                          await onActivate(role.id);
                      })();
                    }}
                  >
                    {ar ? "تفعيل الدور" : "Activate role"}
                  </button>
                ) : null}
                {mayManage && role.status === "ACTIVE" ? (
                  <button
                    className="role-danger-action"
                    type="button"
                    onClick={() => {
                      void requestConfirmation({
                        title: ar ? "إيقاف الدور" : "Deactivate role",
                        consequence: ar
                          ? "سيتوقف تعيين الدور. يتحدث الوصول الفعلي والجلسة والتنقل فوراً."
                          : "The role can no longer be assigned. Effective access, session, and navigation refresh immediately.",
                        reason: {
                          label: ar ? "السبب" : "Reason",
                          required: true,
                          minimumLength: 3,
                        },
                        execute: (reason) => onDeactivate(role.id, reason),
                      });
                    }}
                  >
                    {ar ? "إيقاف الدور" : "Deactivate role"}
                  </button>
                ) : null}
              </div>
            </section>

            {mode === "edit" && mayManage ? (
              <form
                className="role-workspace-form role-workspace-form--compact"
                onSubmit={(event) => {
                  event.preventDefault();
                  const data = new FormData(event.currentTarget);
                  const nameAr = formText(data, "nameAr");
                  void onUpdate(role.id, {
                    nameEn: formText(data, "nameEn"),
                    ...(nameAr === "" ? {} : { nameAr }),
                  });
                }}
              >
                <SectionHeading
                  eyebrow={ar ? "الأسماء المعروضة" : "Display names"}
                  title={ar ? "تحديث هوية الدور" : "Update role identity"}
                  description={
                    ar
                      ? "يظل الرمز ثابتاً، ويمكنك تحديث الأسماء التي تظهر في واجهة الإدارة."
                      : "The role code stays fixed; update the names shown throughout Management."
                  }
                  icon="edit"
                />
                <div className="role-workspace-form__fields role-workspace-form__fields--two">
                  <label>
                    <span>{ar ? "الاسم بالإنجليزية" : "English name"}</span>
                    <input defaultValue={role.name.en} name="nameEn" required />
                  </label>
                  <label>
                    <span>{ar ? "الاسم بالعربية" : "Arabic name"}</span>
                    <input defaultValue={role.name.ar ?? ""} name="nameAr" />
                  </label>
                </div>
                <footer className="role-workspace-form__actions">
                  <button className="role-primary-action" type="submit">
                    {ar ? "حفظ التغييرات" : "Save changes"}
                  </button>
                </footer>
              </form>
            ) : null}

            {mayReadCatalogue ? (
              <PermissionCatalogue
                assigned={role.permissions}
                disabled={submitting}
                locale={locale}
                mayManage={mayManage}
                onAssign={(permission) => {
                  void confirmPermissionChange(
                    locale,
                    permission,
                    "assign",
                    () => onAssign(role.id, permission.id),
                  );
                }}
                onRemove={(permission) => {
                  void confirmPermissionChange(
                    locale,
                    permission,
                    "remove",
                    () => onRemove(role.id, permission.id),
                  );
                }}
                permissions={permissions}
              />
            ) : (
              <WorkspaceMessage
                ar={ar}
                kind="limited"
                text={
                  ar
                    ? "كتالوج الصلاحيات غير متاح لهذا الحساب."
                    : "The permission catalogue is unavailable for this account."
                }
              />
            )}
          </>
        )}
      </div>
    </section>
  );
}

function PermissionCatalogue({
  assigned,
  disabled,
  locale,
  mayManage,
  onAssign,
  onRemove,
  permissions,
}: {
  readonly assigned: readonly PermissionCatalogueItem[];
  readonly disabled: boolean;
  readonly locale: "ar" | "en";
  readonly mayManage: boolean;
  readonly onAssign: (permission: PermissionCatalogueItem) => void;
  readonly onRemove: (permission: PermissionCatalogueItem) => void;
  readonly permissions: readonly PermissionCatalogueItem[];
}) {
  const ar = locale === "ar";
  const assignedIds = new Set(assigned.map((item) => item.id));
  const groups = groupPermissions(permissions);
  return (
    <section
      aria-labelledby="permission-catalogue-title"
      className="role-permission-catalogue"
    >
      <header className="role-permission-catalogue__header">
        <SectionHeading
          eyebrow={ar ? "وصول دقيق" : "Exact access"}
          title={ar ? "كتالوج الصلاحيات" : "Permission catalogue"}
          description={
            ar
              ? "الصلاحيات مجمعة في بطاقات حسب المجال والمورد لتسهيل المراجعة الآمنة."
              : "Permissions are grouped into domain and resource cards for clear, safe review."
          }
          icon="permissions"
          titleId="permission-catalogue-title"
        />
        <div className="role-permission-catalogue__metrics">
          <span>
            <strong>{assignedIds.size}</strong>
            {ar ? "ممنوحة" : "Granted"}
          </span>
          <span>
            <strong>{permissions.length}</strong>
            {ar ? "متاحة" : "Available"}
          </span>
          <span>
            <strong>{groups.length}</strong>
            {ar ? "مجالات" : "Domains"}
          </span>
        </div>
      </header>
      <aside className="role-permission-catalogue__note">
        <span aria-hidden="true">✓</span>
        <p>
          {ar
            ? "المصدر هو كتالوج الخادم المولّد. لا تُخمَّن الصلاحيات غير المعتمدة، وكل تغيير عالي المخاطر يتطلب تأكيداً صريحاً."
            : "The source is the generated backend catalogue. Unknown permissions are never inferred, and every high-privilege change requires explicit confirmation."}
        </p>
      </aside>
      <div className="role-permission-domains">
        {groups.map((domain) => (
          <section className="role-permission-domain-card" key={domain.domain}>
            <header className="role-permission-domain-card__header">
              <span aria-hidden="true">
                {domain.domain.slice(0, 1).toUpperCase()}
              </span>
              <div>
                <p>{ar ? "مجال الصلاحيات" : "Permission domain"}</p>
                <h3>
                  <bdi>
                    {ar ? arabicDomainLabel(domain.domain) : domain.domain}
                  </bdi>
                </h3>
              </div>
              <strong>
                {domain.resources.length} {ar ? "موارد" : "resources"}
              </strong>
            </header>
            <div className="role-permission-resources">
              {domain.resources.map((resource) => {
                const assignedCount = resource.permissions.filter(
                  (permission) => assignedIds.has(permission.id),
                ).length;
                return (
                  <section
                    className="role-permission-resource-card"
                    key={`${domain.domain}.${resource.resource}`}
                  >
                    <header className="role-permission-resource-card__header">
                      <div>
                        <span>{ar ? "المورد" : "Resource"}</span>
                        <h4>
                          <bdi>
                            {ar
                              ? arabicResourceLabel(resource.resource)
                              : resource.resource}
                          </bdi>
                        </h4>
                      </div>
                      <span>
                        {assignedCount}/{resource.permissions.length}{" "}
                        {ar ? "ممنوحة" : "granted"}
                      </span>
                    </header>
                    <ul className="role-permission-list">
                      {resource.permissions.map((permission) => {
                        const highRisk = isApprovedHighRiskPermission(
                          permission.code,
                        );
                        const isAssigned = assignedIds.has(permission.id);
                        return (
                          <li data-assigned={isAssigned} key={permission.id}>
                            <div className="role-permission-list__copy">
                              <div className="role-permission-list__code-row">
                                <bdi
                                  data-high-risk={highRisk ? "true" : "false"}
                                >
                                  {permission.code}
                                </bdi>
                                {isAssigned ? (
                                  <span className="role-permission-badge role-permission-badge--assigned">
                                    {ar ? "ممنوحة" : "Granted"}
                                  </span>
                                ) : null}
                                {highRisk ? (
                                  <span className="role-permission-badge role-permission-badge--risk">
                                    {ar
                                      ? "صلاحية عالية المخاطر"
                                      : "High privilege"}
                                  </span>
                                ) : null}
                              </div>
                              <p>
                                {ar
                                  ? arabicPermissionDescription(permission)
                                  : permission.description.en}
                              </p>
                            </div>
                            {mayManage ? (
                              <button
                                className={
                                  isAssigned
                                    ? "role-permission-action role-permission-action--remove"
                                    : "role-permission-action"
                                }
                                disabled={disabled}
                                type="button"
                                onClick={() => {
                                  if (isAssigned) onRemove(permission);
                                  else onAssign(permission);
                                }}
                              >
                                {isAssigned
                                  ? ar
                                    ? "إزالة"
                                    : "Remove"
                                  : ar
                                    ? "تعيين"
                                    : "Assign"}
                              </button>
                            ) : null}
                          </li>
                        );
                      })}
                    </ul>
                  </section>
                );
              })}
            </div>
          </section>
        ))}
      </div>
    </section>
  );
}

function SectionHeading({
  eyebrow,
  title,
  description,
  icon,
  titleId,
}: {
  readonly eyebrow: string;
  readonly title: string;
  readonly description: string;
  readonly icon: "identity" | "overview" | "edit" | "permissions";
  readonly titleId?: string;
}) {
  return (
    <header className="role-section-heading">
      <span
        aria-hidden="true"
        className="role-section-heading__icon"
        data-icon={icon}
      >
        {icon === "permissions"
          ? "✓"
          : icon === "edit"
            ? "✎"
            : icon === "overview"
              ? "#"
              : "Aa"}
      </span>
      <div>
        <span>{eyebrow}</span>
        <h2 id={titleId}>{title}</h2>
        <p>{description}</p>
      </div>
    </header>
  );
}

function WorkspaceMessage({
  ar,
  kind,
  text,
}: {
  readonly ar: boolean;
  readonly kind: "error" | "limited";
  readonly text: string;
}) {
  return (
    <section
      className="role-workspace__message"
      data-kind={kind}
      role={kind === "error" ? "alert" : "status"}
    >
      <span aria-hidden="true">{kind === "error" ? "!" : "i"}</span>
      <div>
        <h2>
          {kind === "error"
            ? ar
              ? "تعذر فتح الدور"
              : "Role unavailable"
            : ar
              ? "وصول محدود"
              : "Limited access"}
        </h2>
        <p>{text}</p>
      </div>
    </section>
  );
}

async function confirmPermissionChange(
  locale: "ar" | "en",
  permission: PermissionCatalogueItem,
  action: "assign" | "remove",
  execute: () => Promise<void>,
): Promise<void> {
  const warning = permissionChangeWarning(permission, action, locale);
  await requestConfirmation({
    title: warning.title,
    consequence: warning.consequence,
    execute,
  });
}
