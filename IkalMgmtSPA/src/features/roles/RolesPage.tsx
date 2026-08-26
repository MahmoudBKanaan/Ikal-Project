import { useState } from "react";
import { requestConfirmation } from "@shared/ui/confirmation-flow";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import type { RoleListItem, RolesState } from "./model";

export function RolesPage({
  locale,
  scope,
  state = { kind: "disabled" },
  mayManage = false,
  onActivate,
  onDeactivate,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: RolesState;
  readonly mayManage?: boolean;
  readonly onActivate?: (id: string) => void;
  readonly onDeactivate?: (id: string, reason: string) => void;
}) {
  const ar = locale === "ar";
  const [query, setQuery] = useState("");
  const roles = state.kind === "success" ? filterRoles(state.roles, query) : [];
  const listKind =
    state.kind === "success" && roles.length === 0 && query.trim() !== ""
      ? "filtered-empty"
      : state.kind;
  void scope;
  return (
    <section aria-labelledby="roles-title" className="roles-page">
      <PageMeta
        breadcrumbs={ar ? ["الرئيسية", "الأدوار"] : ["Home", "Roles"]}
        title={ar ? "الأدوار" : "Roles"}
      />
      <h1 id="roles-title">{ar ? "الأدوار" : "Roles"}</h1>
      {mayManage ? (
        <p>
          <SpaLink href="/security/roles/new">
            {ar ? "إنشاء دور" : "Create role"}
          </SpaLink>
        </p>
      ) : null}
      <div className="roles-layout">
        <section
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          className="roles-state"
          role={isErrorState(listKind) ? "alert" : "status"}
        >
          <h2>{message(listKind, ar)}</h2>
          {state.kind === "success" ? (
            <>
              <label className="md-search-control">
                <span className="visually-hidden">{ar ? "بحث" : "Search"}</span>
                <input
                  aria-label={ar ? "بحث" : "Search"}
                  placeholder={ar ? "بحث" : "Search"}
                  type="search"
                  value={query}
                  onChange={(event) => {
                    setQuery(event.currentTarget.value);
                  }}
                />
              </label>
              {listKind === "success" ? (
                <ul className="roles-list">
                  {roles.map((role) => (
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
                      <SpaLink href={`/security/roles/${role.id}`}>
                        {ar ? "التفاصيل" : "Details"}
                      </SpaLink>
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
                                onActivate?.(role.id);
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
                              execute: (reason) =>
                                Promise.resolve(
                                  onDeactivate?.(role.id, reason),
                                ),
                            });
                          }}
                        >
                          {ar ? "إيقاف" : "Deactivate"}
                        </button>
                      ) : null}
                    </li>
                  ))}
                </ul>
              ) : null}
            </>
          ) : state.kind === "disabled" ? (
            <p>
              {ar
                ? "لا يتم تحميل الأدوار حتى اكتمال عقد الجلسة وتفعيل الوحدة."
                : "Roles are not loaded until the session contract and module activation are complete."}
            </p>
          ) : null}
        </section>
        <aside
          aria-label={ar ? "حالة عقد الصلاحيات" : "Permission contract status"}
          className="roles-contract"
        >
          <h2>{ar ? "حالة التفعيل" : "Activation status"}</h2>
          <p>
            {state.kind === "disabled"
              ? ar
                ? "موقوفة بأمان"
                : "Safely disabled"
              : ar
                ? "متصلة بالخادم"
                : "Backend connected"}
          </p>
        </aside>
      </div>
    </section>
  );
}

function filterRoles(
  roles: readonly RoleListItem[],
  query: string,
): readonly RoleListItem[] {
  const needle = query.trim().toLowerCase();
  if (needle === "") return roles;
  return roles.filter(
    (role) =>
      role.code.toLowerCase().includes(needle) ||
      role.name.en.toLowerCase().includes(needle) ||
      (role.name.ar ?? "").toLowerCase().includes(needle),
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
