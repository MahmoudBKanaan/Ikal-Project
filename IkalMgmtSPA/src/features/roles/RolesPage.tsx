import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import type { PermissionCatalogueItem, RoleDetail, RolesState } from "./model";

export function RolesPage({
  locale,
  scope,
  state = { kind: "disabled" },
  detail = null,
  permissions = [],
  mayManage = false,
  onSelect,
  onAssign,
  onRemove,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: RolesState;
  readonly detail?: RoleDetail | null;
  readonly permissions?: readonly PermissionCatalogueItem[];
  readonly mayManage?: boolean;
  readonly onSelect?: (id: string) => void;
  readonly onAssign?: (r: string, p: string) => void;
  readonly onRemove?: (r: string, p: string) => void;
}) {
  const ar = locale === "ar";
  void scope;
  return (
    <section aria-labelledby="roles-title" className="roles-page">
      <PageMeta
        breadcrumbs={ar ? ["الرئيسية", "الأدوار"] : ["Home", "Roles"]}
        title={ar ? "الأدوار" : "Roles"}
      />
      <h1 id="roles-title">{ar ? "الأدوار" : "Roles"}</h1>
      <div className="roles-layout">
        <section
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          className="roles-state"
          role={isErrorState(state.kind) ? "alert" : "status"}
        >
          <h2>{message(state.kind, ar)}</h2>
          {state.kind === "success" ? (
            <ul className="roles-list">
              {state.roles.map((role) => (
                <li key={role.id}>
                  <strong>
                    {ar ? (role.name.ar ?? role.name.en) : role.name.en}
                  </strong>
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
                  {onSelect ? (
                    <button
                      type="button"
                      onClick={() => {
                        onSelect(role.id);
                      }}
                    >
                      {ar ? "التفاصيل" : "Details"}
                    </button>
                  ) : null}
                </li>
              ))}
            </ul>
          ) : (
            <p>
              {ar
                ? "لا يتم تحميل الأدوار حتى اكتمال عقد الجلسة وتفعيل الوحدة."
                : "Roles are not loaded until the session contract and module activation are complete."}
            </p>
          )}
        </section>
        <aside
          aria-label={ar ? "حالة عقد الصلاحيات" : "Permission contract status"}
          className="roles-contract"
        >
          <h2>{ar ? "حالة التفعيل" : "Activation status"}</h2>
          <p>{ar ? "موقوفة بأمان" : "Safely disabled"}</p>
        </aside>
      </div>
      {detail ? (
        <aside>
          <h2>{ar ? "تفاصيل الدور" : "Role detail"}</h2>
          <bdi>{detail.code}</bdi>
          <ul>
            {detail.permissions.map((p) => (
              <li key={p.id}>
                {p.code}
                {mayManage ? (
                  <button
                    type="button"
                    onClick={() =>
                      window.confirm("Remove permission?") &&
                      onRemove?.(detail.id, p.id)
                    }
                  >
                    Remove
                  </button>
                ) : null}
              </li>
            ))}
          </ul>
          {mayManage ? (
            <label>
              Permission
              <select
                defaultValue=""
                onChange={(e) => {
                  if (e.currentTarget.value)
                    onAssign?.(detail.id, e.currentTarget.value);
                }}
              >
                <option value="">Select</option>
                {permissions
                  .filter((p) => !detail.permissions.some((x) => x.id === p.id))
                  .map((p) => (
                    <option key={p.id} value={p.id}>
                      {p.code}
                    </option>
                  ))}
              </select>
            </label>
          ) : null}
        </aside>
      ) : null}
    </section>
  );
}

function message(kind: RolesState["kind"], ar: boolean): string {
  const messages = {
    disabled: ["إدارة الأدوار غير متاحة", "Role management is unavailable"],
    loading: ["جارٍ تحميل الأدوار", "Loading roles"],
    empty: ["لا توجد أدوار", "No roles"],
    "filtered-empty": ["لا توجد نتائج مطابقة", "No matching roles"],
    "permission-limited": ["الوصول غير متاح", "Role access is unavailable"],
    validation: ["تعذر التحقق من الدور", "Role validation failed"],
    conflict: ["تغير الدور على الخادم", "Role changed on the server"],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": [
      "خدمة الأدوار غير متاحة",
      "Role service is unavailable",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    submitting: ["جارٍ حفظ الدور", "Saving role"],
    "not-found": ["الصفحة غير متاحة", "Page unavailable"],
    success: ["دليل الأدوار", "Role directory"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function isErrorState(kind: RolesState["kind"]): boolean {
  return [
    "validation",
    "conflict",
    "rate-limited",
    "integration-error",
    "offline",
    "not-found",
  ].includes(kind);
}

export default RolesPage;
