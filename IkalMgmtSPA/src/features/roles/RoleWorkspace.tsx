import { requestConfirmation } from "@shared/ui/confirmation-flow";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import type { CreateRoleRequest, UpdateRoleRequest } from "./api";
import {
  groupPermissions,
  isApprovedHighRiskPermission,
  permissionChangeWarning,
  type PermissionCatalogueItem,
  type RoleDetail,
  type RolesState,
} from "./model";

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
  return (
    <section aria-labelledby="role-workspace-title" className="role-workspace">
      <PageMeta
        breadcrumbs={
          ar ? ["الرئيسية", "الأدوار", title] : ["Home", "Roles", title]
        }
        title={title}
      />
      <p>
        <SpaLink href="/security/roles">{ar ? "كل الأدوار" : "All roles"}</SpaLink>
      </p>
      <h1 id="role-workspace-title">{title}</h1>
      {state === "loading" || state === "submitting" || submitting ? (
        <p role="status" aria-busy="true">
          {ar ? "جارٍ حفظ الدور" : "Saving role"}
        </p>
      ) : state === "not-found" && mode !== "create" ? (
        <p role="alert">{ar ? "الصفحة غير متاحة" : "Page unavailable"}</p>
      ) : state === "permission-limited" ? (
        <p role="status">{ar ? "الوصول غير متاح" : "Role access is unavailable"}</p>
      ) : mode === "create" ? (
        <form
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
          {companyId === null ? (
            <p role="alert">
              {ar
                ? "تعذر التحقق من الدور"
                : "Role validation failed"}
            </p>
          ) : null}
          <label>
            {ar ? "الرمز" : "Code"}
            <input name="code" required autoComplete="off" />
          </label>
          <label>
            {ar ? "الاسم بالإنجليزية" : "English name"}
            <input name="nameEn" required />
          </label>
          <label>
            {ar ? "الاسم بالعربية" : "Arabic name"}
            <input name="nameAr" />
          </label>
          <p>
            {ar
              ? "رمز الدور ثابت بعد الإنشاء."
              : "The role code is immutable after create."}
          </p>
          <button disabled={!mayManage || companyId === null} type="submit">
            {ar ? "إنشاء" : "Create"}
          </button>
        </form>
      ) : role === null ? (
        <p role="alert">{ar ? "الصفحة غير متاحة" : "Page unavailable"}</p>
      ) : (
        <>
          <dl>
            <div>
              <dt>{ar ? "الرمز" : "Code"}</dt>
              <dd>
                <bdi>{role.code}</bdi>
              </dd>
            </div>
            <div>
              <dt>{ar ? "الحالة" : "Status"}</dt>
              <dd>{role.status}</dd>
            </div>
            <div>
              <dt>{ar ? "المعرّف" : "Identifier"}</dt>
              <dd>
                <bdi>{role.id}</bdi>
              </dd>
            </div>
          </dl>
          {mode === "edit" && mayManage ? (
            <form
              onSubmit={(event) => {
                event.preventDefault();
                const data = new FormData(event.currentTarget);
                void onUpdate(role.id, {
                  nameEn: formText(data, "nameEn"),
                  nameAr: formText(data, "nameAr") || undefined,
                });
              }}
            >
              <label>
                {ar ? "الاسم بالإنجليزية" : "English name"}
                <input
                  defaultValue={role.name.en}
                  name="nameEn"
                  required
                />
              </label>
              <label>
                {ar ? "الاسم بالعربية" : "Arabic name"}
                <input defaultValue={role.name.ar ?? ""} name="nameAr" />
              </label>
              <button type="submit">{ar ? "حفظ" : "Save"}</button>
            </form>
          ) : (
            <p>
              {ar ? (role.name.ar ?? role.name.en) : role.name.en}
            </p>
          )}
          {mode === "detail" && mayManage ? (
            <p>
              <SpaLink href={`/security/roles/${role.id}/edit`}>
                {ar ? "تعديل" : "Edit"}
              </SpaLink>
            </p>
          ) : null}
          {mayManage && role.status === "INACTIVE" ? (
            <button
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
              {ar ? "تفعيل" : "Activate"}
            </button>
          ) : null}
          {mayManage && role.status === "ACTIVE" ? (
            <button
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
              {ar ? "إيقاف" : "Deactivate"}
            </button>
          ) : null}
          {mayReadCatalogue ? (
            <PermissionCatalogue
              assigned={role.permissions}
              locale={locale}
              mayManage={mayManage}
              onAssign={(permission) => {
                void confirmPermissionChange(locale, permission, "assign", () =>
                  onAssign(role.id, permission.id),
                );
              }}
              onRemove={(permission) => {
                void confirmPermissionChange(locale, permission, "remove", () =>
                  onRemove(role.id, permission.id),
                );
              }}
              permissions={permissions}
            />
          ) : (
            <p role="status">
              {ar
                ? "كتالوج الصلاحيات غير متاح لهذا الحساب."
                : "The permission catalogue is unavailable for this account."}
            </p>
          )}
        </>
      )}
    </section>
  );
}

function PermissionCatalogue({
  assigned,
  locale,
  mayManage,
  onAssign,
  onRemove,
  permissions,
}: {
  readonly assigned: readonly PermissionCatalogueItem[];
  readonly locale: "ar" | "en";
  readonly mayManage: boolean;
  readonly onAssign: (permission: PermissionCatalogueItem) => void;
  readonly onRemove: (permission: PermissionCatalogueItem) => void;
  readonly permissions: readonly PermissionCatalogueItem[];
}) {
  const ar = locale === "ar";
  const assignedIds = new Set(assigned.map((item) => item.id));
  return (
    <section aria-labelledby="permission-catalogue-title">
      <h2 id="permission-catalogue-title">
        {ar ? "كتالوج الصلاحيات" : "Permission catalogue"}
      </h2>
      <p>
        {ar
          ? "المصدر هو كتالوج الخادم المولّد. لا تُخمَّن الصلاحيات غير المعتمدة."
          : "Source is the generated backend catalogue. Unknown codes are never classified as safe or dangerous."}
      </p>
      {groupPermissions(permissions).map((domain) => (
        <section key={domain.domain}>
          <h3>
            <bdi>{domain.domain}</bdi>
          </h3>
          {domain.resources.map((resource) => (
            <section key={`${domain.domain}.${resource.resource}`}>
              <h4>
                <bdi>{resource.resource}</bdi>
              </h4>
              <ul>
                {resource.permissions.map((permission) => {
                  const highRisk = isApprovedHighRiskPermission(
                    permission.code,
                  );
                  const isAssigned = assignedIds.has(permission.id);
                  return (
                    <li key={permission.id}>
                      <bdi data-high-risk={highRisk ? "true" : "false"}>
                        {permission.code}
                      </bdi>
                      {highRisk ? (
                        <span>
                          {ar ? "صلاحية عالية المخاطر" : "High privilege"}
                        </span>
                      ) : null}
                      <span>
                        {ar
                          ? (permission.description.ar ??
                            permission.description.en)
                          : permission.description.en}
                      </span>
                      {mayManage ? (
                        isAssigned ? (
                          <button
                            type="button"
                            onClick={() => {
                              onRemove(permission);
                            }}
                          >
                            {ar ? "إزالة" : "Remove"}
                          </button>
                        ) : (
                          <button
                            type="button"
                            onClick={() => {
                              onAssign(permission);
                            }}
                          >
                            {ar ? "تعيين" : "Assign"}
                          </button>
                        )
                      ) : null}
                    </li>
                  );
                })}
              </ul>
            </section>
          ))}
        </section>
      ))}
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
