import { useState } from "react";
import { requestConfirmation } from "@shared/ui/confirmation-flow";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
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
      <header className="roles-hero">
        <div className="roles-hero__copy">
          <span className="roles-eyebrow">
            {ar ? "الأمان والوصول" : "Security & access"}
          </span>
          <h1 id="roles-title">{ar ? "الأدوار" : "Roles"}</h1>
          <p>
            {ar
              ? "نظّم صلاحيات الفريق وراجع حالة كل دور من مكان واحد."
              : "Organize team permissions and review every role from one focused workspace."}
          </p>
        </div>
        {mayManage ? (
          <SpaLink className="roles-create-action" href="/security/roles/new">
            <span aria-hidden="true">+</span>
            {ar ? "إنشاء دور" : "Create role"}
          </SpaLink>
        ) : null}
      </header>
      <div className="roles-layout">
        <section
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          className="roles-state"
          role={isErrorState(listKind) ? "alert" : "status"}
        >
          <header className="roles-state__header">
            <div>
              <span className="roles-eyebrow">
                {ar ? "دليل الوصول" : "Access directory"}
              </span>
              <h2>{message(listKind, ar)}</h2>
            </div>
            {state.kind === "success" ? (
              <span
                className="roles-count"
                aria-label={ar ? "عدد الأدوار" : "Role count"}
              >
                {roles.length}
              </span>
            ) : null}
          </header>
          {state.kind === "success" ? (
            <>
              <label className="md-search-control">
                <span className="visually-hidden">{ar ? "بحث" : "Search"}</span>
                <svg aria-hidden="true" viewBox="0 0 24 24">
                  <circle cx="11" cy="11" r="6.5" />
                  <path d="m16 16 4 4" />
                </svg>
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
                      <header className="roles-list__header">
                        <span
                          aria-hidden="true"
                          className="roles-list__monogram"
                        >
                          {(ar ? (role.name.ar ?? role.name.en) : role.name.en)
                            .trim()
                            .charAt(0)
                            .toLocaleUpperCase(locale)}
                        </span>
                        <div>
                          <strong>
                            {ar ? (role.name.ar ?? role.name.en) : role.name.en}
                          </strong>
                          <span>{ar ? "دور وصول" : "Access role"}</span>
                        </div>
                        <span
                          className="roles-status"
                          data-status={role.status.toLowerCase()}
                        >
                          <span aria-hidden="true" />
                          {operationalValueLabel(role.status, ar)}
                        </span>
                      </header>
                      <dl className="roles-list__metadata">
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
                      </dl>
                      <footer className="roles-list__actions">
                        <SpaLink href={`/security/roles/${role.id}`}>
                          {ar ? "التفاصيل" : "Details"}
                          <span aria-hidden="true">→</span>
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
                            className="roles-list__deactivate"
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
                      </footer>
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
