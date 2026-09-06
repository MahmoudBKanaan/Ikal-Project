import {
  requestConfirmation,
  requestTextInput,
} from "@shared/ui/confirmation-flow";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import {
  formatRiyadhInstant,
  parseUtcInstant,
} from "@shared/api/adapters/date-time";
import {
  activeUserDirectoryFilterCount,
  defaultUserDirectoryFilters,
  filterUserDirectory,
  userDirectoryStatuses,
  userDirectoryTypes,
  type UserDirectoryFilters,
  type UserDirectoryRow,
  type UserSessionRow,
  type UsersState,
} from "./model";
import type { EffectiveAccess, ProvisionInternalUserRequest } from "./api";
import type { RoleListItem } from "@features/roles/model";
import {
  scopeTypeDetails,
  type AccessScopeListItem,
} from "@features/scopes/model";
import { highPrivilegeAssignmentConsequence } from "./privilege-policy";
import { criticalAccessDecision } from "./critical-access-safety";
import { useFocusLayer } from "@shared/ui/use-focus-layer";
import { useId, useState, type ReactNode } from "react";
import { operationalValueLabel } from "@shared/localization/operational-value-label";

export type UserInspectorView = "detail" | "access" | "sessions";

export interface UserInspectorState {
  readonly view: UserInspectorView;
  readonly userId: string;
  readonly userLabel: string;
  readonly status: "loading" | "success" | "error";
}

type UserAccessAction =
  "assign-role" | "remove-role" | "assign-scope" | "remove-scope";

interface UserAccessActionState {
  readonly action: UserAccessAction;
  readonly user: UserDirectoryRow;
}

export function UsersPage({
  locale,
  scope,
  state = { kind: "disabled" },
  access = null,
  detail = null,
  sessions = [],
  canManage = false,
  canManageScopes = false,
  roleCatalogue = [],
  scopeCatalogue = [],
  onCreate,
  onUpdate,
  onDisable,
  onActivate,
  onAssignRole,
  onRemoveRole,
  onAssignScope,
  onRemoveScope,
  onPreview,
  onRevoke,
  onOpenDetail,
  onListSessions,
  inspector = null,
  onCloseInspector,
  onRetryInspector,
  currentUserId = null,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: UsersState;
  readonly access?: EffectiveAccess | null;
  readonly detail?: UserDirectoryRow | null;
  readonly sessions?: readonly UserSessionRow[];
  readonly canManage?: boolean;
  readonly canManageScopes?: boolean;
  readonly roleCatalogue?: readonly RoleListItem[];
  readonly scopeCatalogue?: readonly AccessScopeListItem[];
  readonly currentUserId?: string | null;
  readonly onCreate?: (body: ProvisionInternalUserRequest) => void;
  readonly onUpdate?: (id: string, name: string) => void;
  readonly onDisable?: (id: string, reason: string) => void;
  readonly onActivate?: (id: string) => void;
  readonly onAssignRole?: (u: string, r: string) => void;
  readonly onRemoveRole?: (u: string, r: string) => void;
  readonly onAssignScope?: (u: string, s: string) => void;
  readonly onRemoveScope?: (u: string, s: string) => void;
  readonly onPreview?: (id: string, label: string) => void;
  readonly onRevoke?: (id: string) => void;
  readonly onOpenDetail?: (id: string, label: string) => void;
  readonly onListSessions?: (id: string, label: string) => void;
  readonly inspector?: UserInspectorState | null;
  readonly onCloseInspector?: () => void;
  readonly onRetryInspector?: () => void;
}) {
  const ar = locale === "ar";
  const [createExpanded, setCreateExpanded] = useState(false);
  const [filtersExpanded, setFiltersExpanded] = useState(false);
  const [filters, setFilters] = useState<UserDirectoryFilters>({
    ...defaultUserDirectoryFilters,
  });
  const [draftFilters, setDraftFilters] = useState<UserDirectoryFilters>({
    ...defaultUserDirectoryFilters,
  });
  const [accessAction, setAccessAction] =
    useState<UserAccessActionState | null>(null);
  const formText = (data: FormData, key: string) => {
    const value = data.get(key);
    return typeof value === "string" ? value : "";
  };
  const directoryUsers = state.kind === "success" ? state.users : [];
  const visibleUsers = filterUserDirectory(directoryUsers, filters, locale);
  const activeFilters = activeUserDirectoryFilterCount(filters);
  const availableRoleCodes = Array.from(
    new Set([
      ...roleCatalogue.map((role) => role.code),
      ...directoryUsers.flatMap((user) => user.roleCodes),
    ]),
  ).sort((left, right) => left.localeCompare(right, locale));
  void scope;
  return (
    <section aria-labelledby="users-title" className="users-page">
      <header className="users-page__header">
        <PageMeta
          breadcrumbs={ar ? ["الرئيسية", "المستخدمون"] : ["Home", "Users"]}
          title={ar ? "المستخدمون" : "Users"}
        />
        <p className="users-page__eyebrow">
          {ar ? "الأمان والتحكم بالوصول" : "Security and access"}
        </p>
        <div className="users-page__title-row">
          <h1 id="users-title">{ar ? "المستخدمون" : "Users"}</h1>
          <div className="users-page__header-actions">
            <button
              aria-controls="users-filter-card"
              aria-expanded={filtersExpanded}
              className="users-filter-toggle"
              onClick={() => {
                setFiltersExpanded((expanded) => {
                  if (!expanded) setCreateExpanded(false);
                  return !expanded;
                });
              }}
              type="button"
            >
              <span aria-hidden="true" className="users-filter-toggle__icon">
                <svg focusable="false" viewBox="0 0 24 24">
                  <path d="M5 7h14M5 12h14M5 17h14" />
                </svg>
              </span>
              <span>{ar ? "تصفية المستخدمين" : "Filter users"}</span>
              {activeFilters > 0 ? (
                <span className="users-filter-toggle__count">
                  {activeFilters}
                </span>
              ) : null}
              <span
                aria-hidden="true"
                className="users-filter-toggle__chevron"
                data-expanded={filtersExpanded}
              >
                <svg focusable="false" viewBox="0 0 24 24">
                  <path d="m7 10 5 5 5-5" />
                </svg>
              </span>
            </button>
            {canManage ? (
              <button
                aria-controls="users-create-card"
                aria-expanded={createExpanded}
                className="users-create-toggle"
                onClick={() => {
                  setCreateExpanded((expanded) => {
                    if (!expanded) setFiltersExpanded(false);
                    return !expanded;
                  });
                }}
                type="button"
              >
                <span>{ar ? "إنشاء مستخدم جديد" : "Create new user"}</span>
                <span aria-hidden="true" className="users-create-toggle__icon">
                  {createExpanded ? "−" : "+"}
                </span>
              </button>
            ) : null}
          </div>
        </div>
        <p className="users-page__supporting-text">
          {ar
            ? "إدارة حسابات المستخدمين والأدوار والنطاقات والجلسات من مساحة عمل واحدة."
            : "Manage user accounts, roles, scopes, and sessions from one workspace."}
        </p>
      </header>
      {filtersExpanded ? (
        <form
          aria-labelledby="users-filter-title"
          className="users-filter-card"
          id="users-filter-card"
          onSubmit={(event) => {
            event.preventDefault();
            setFilters({ ...draftFilters, query: draftFilters.query.trim() });
          }}
        >
          <header className="users-filter-card__heading">
            <div>
              <span>{ar ? "عرض الدليل" : "Directory view"}</span>
              <h2 id="users-filter-title">
                {ar ? "تصفية المستخدمين" : "Filter users"}
              </h2>
              <p>
                {ar
                  ? "ضيّق النتائج حسب بيانات الحساب والوصول وحالة الجلسات."
                  : "Narrow the directory by account, access, and session criteria."}
              </p>
            </div>
            <span className="users-filter-card__result-count" role="status">
              {ar
                ? `${String(visibleUsers.length)} من ${String(directoryUsers.length)}`
                : `${String(visibleUsers.length)} of ${String(directoryUsers.length)}`}
            </span>
          </header>
          <div className="users-filter-card__fields">
            <label className="users-filter-card__search">
              <span>{ar ? "البحث" : "Search"}</span>
              <input
                autoComplete="off"
                onChange={(event) => {
                  setDraftFilters({
                    ...draftFilters,
                    query: event.target.value,
                  });
                }}
                placeholder={
                  ar
                    ? "الاسم أو جهة الاتصال أو المعرّف أو الدور"
                    : "Name, contact, identifier, or role"
                }
                type="search"
                value={draftFilters.query}
              />
            </label>
            <label>
              <span>{ar ? "نوع المستخدم" : "User type"}</span>
              <select
                onChange={(event) => {
                  setDraftFilters({
                    ...draftFilters,
                    userType: event.target
                      .value as UserDirectoryFilters["userType"],
                  });
                }}
                value={draftFilters.userType}
              >
                <option value="ALL">{ar ? "كل الأنواع" : "All types"}</option>
                {userDirectoryTypes.map((type) => (
                  <option key={type} value={type}>
                    {userTypeLabel(type, ar)}
                  </option>
                ))}
              </select>
            </label>
            <label>
              <span>{ar ? "الحالة" : "Status"}</span>
              <select
                onChange={(event) => {
                  setDraftFilters({
                    ...draftFilters,
                    status: event.target
                      .value as UserDirectoryFilters["status"],
                  });
                }}
                value={draftFilters.status}
              >
                <option value="ALL">
                  {ar ? "كل الحالات" : "All statuses"}
                </option>
                {userDirectoryStatuses.map((status) => (
                  <option key={status} value={status}>
                    {userStatusLabel(status, ar)}
                  </option>
                ))}
              </select>
            </label>
            <label>
              <span>{ar ? "الدور" : "Role"}</span>
              <select
                onChange={(event) => {
                  setDraftFilters({
                    ...draftFilters,
                    roleCode: event.target.value,
                  });
                }}
                value={draftFilters.roleCode}
              >
                <option value="">{ar ? "كل الأدوار" : "All roles"}</option>
                {availableRoleCodes.map((code) => (
                  <option key={code} value={code}>
                    {roleFilterLabel(code, roleCatalogue, locale)}
                  </option>
                ))}
              </select>
            </label>
            <label>
              <span>{ar ? "المصادقة المتعددة" : "MFA"}</span>
              <select
                onChange={(event) => {
                  setDraftFilters({
                    ...draftFilters,
                    mfa: event.target.value as UserDirectoryFilters["mfa"],
                  });
                }}
                value={draftFilters.mfa}
              >
                <option value="ALL">
                  {ar ? "كل الحالات" : "All MFA states"}
                </option>
                <option value="ENABLED">{ar ? "مفعلة" : "Enabled"}</option>
                <option value="DISABLED">
                  {ar ? "غير مفعلة" : "Disabled"}
                </option>
                <option value="UNKNOWN">{ar ? "غير معروفة" : "Unknown"}</option>
              </select>
            </label>
            <label>
              <span>{ar ? "قفل الحساب" : "Account lock"}</span>
              <select
                onChange={(event) => {
                  setDraftFilters({
                    ...draftFilters,
                    account: event.target
                      .value as UserDirectoryFilters["account"],
                  });
                }}
                value={draftFilters.account}
              >
                <option value="ALL">
                  {ar ? "كل الحسابات" : "All accounts"}
                </option>
                <option value="LOCKED">{ar ? "مقفلة" : "Locked"}</option>
                <option value="UNLOCKED">
                  {ar ? "غير مقفلة" : "Unlocked"}
                </option>
              </select>
            </label>
            <label>
              <span>{ar ? "الجلسات" : "Sessions"}</span>
              <select
                onChange={(event) => {
                  setDraftFilters({
                    ...draftFilters,
                    sessions: event.target
                      .value as UserDirectoryFilters["sessions"],
                  });
                }}
                value={draftFilters.sessions}
              >
                <option value="ALL">
                  {ar ? "كل المستخدمين" : "All users"}
                </option>
                <option value="ACTIVE">
                  {ar ? "لديهم جلسات نشطة" : "Has active sessions"}
                </option>
                <option value="NONE">
                  {ar ? "دون جلسات نشطة" : "No active sessions"}
                </option>
              </select>
            </label>
          </div>
          <footer className="users-filter-card__actions">
            <button className="users-filter-card__apply" type="submit">
              {ar ? "تطبيق المرشحات" : "Apply filters"}
            </button>
            <button
              className="users-filter-card__reset"
              onClick={() => {
                const reset = { ...defaultUserDirectoryFilters };
                setDraftFilters(reset);
                setFilters(reset);
              }}
              type="button"
            >
              {ar ? "إعادة الضبط" : "Reset"}
            </button>
          </footer>
        </form>
      ) : null}
      {canManage ? (
        <form
          aria-labelledby="users-create-title"
          className="users-create-card"
          hidden={!createExpanded}
          id="users-create-card"
          onSubmit={(e) => {
            e.preventDefault();
            const d = new FormData(e.currentTarget);
            onCreate?.({
              email: formText(d, "email"),
              displayName: formText(d, "name"),
              userType: "INTERNAL",
              temporaryPassword: formText(d, "password"),
              roleIds: d
                .getAll("roleIds")
                .filter((value): value is string => typeof value === "string"),
              accessScopeIds: d
                .getAll("accessScopeIds")
                .filter((value): value is string => typeof value === "string"),
            });
          }}
        >
          <div className="users-create-card__heading">
            <h2 id="users-create-title">
              {ar ? "إنشاء مستخدم داخلي" : "Create internal user"}
            </h2>
            <p>
              {ar
                ? "يُنشأ حساب تسجيل الدخول في موفر الهوية، ويجب تغيير كلمة المرور المؤقتة عند أول دخول."
                : "Creates the sign-in identity in the identity provider. The temporary password must be changed at first sign-in."}
            </p>
          </div>
          <div className="users-create-card__fields">
            <label>
              <span>{ar ? "البريد الإلكتروني" : "Email"}</span>
              <input
                name="email"
                type="email"
                required
                placeholder={ar ? "البريد الإلكتروني" : "Email"}
              />
            </label>
            <label>
              <span>{ar ? "اسم العرض" : "Display name"}</span>
              <input
                name="name"
                required
                placeholder={ar ? "اسم العرض" : "Display name"}
              />
            </label>
            <label>
              <span>{ar ? "كلمة المرور المؤقتة" : "Temporary password"}</span>
              <input
                name="password"
                type="password"
                autoComplete="new-password"
                required
                minLength={8}
                maxLength={1024}
                placeholder={ar ? "كلمة المرور المؤقتة" : "Temporary password"}
              />
            </label>
          </div>
          <div className="users-create-card__access-grid">
            <fieldset
              aria-labelledby="users-create-roles-title"
              className="users-access-card"
            >
              <div className="users-access-card__heading">
                <h3 id="users-create-roles-title">
                  {ar ? "الأدوار الأولية" : "Initial roles"}
                </h3>
                <p>
                  {ar
                    ? "حدد المسؤوليات التي يحصل عليها المستخدم عند إنشاء الحساب."
                    : "Choose the responsibilities granted when the account is created."}
                </p>
              </div>
              <div className="users-access-card__options">
                {roleCatalogue.map((role) => (
                  <label className="users-access-option" key={role.id}>
                    <input
                      aria-label={role.name[locale] ?? role.name.en}
                      name="roleIds"
                      type="checkbox"
                      value={role.id}
                    />
                    <span>
                      <strong>{role.name[locale] ?? role.name.en}</strong>
                      <small>{role.code}</small>
                    </span>
                  </label>
                ))}
              </div>
            </fieldset>
            <fieldset
              aria-labelledby="users-create-scopes-title"
              className="users-access-card"
            >
              <div className="users-access-card__heading">
                <h3 id="users-create-scopes-title">
                  {ar ? "نطاقات الوصول الدقيقة" : "Exact access scopes"}
                </h3>
                <p>
                  {ar
                    ? "قيّد الوصول إلى نطاقات تشغيلية محددة عند الحاجة."
                    : "Limit access to specific operational scopes when needed."}
                </p>
              </div>
              <div className="users-access-card__options">
                {scopeCatalogue.map((item) => (
                  <label
                    className="users-access-option"
                    key={item.accessScopeId}
                  >
                    <input
                      aria-label={item.name[locale] ?? item.name.en}
                      name="accessScopeIds"
                      type="checkbox"
                      value={item.accessScopeId}
                    />
                    <span>
                      <strong>{item.name[locale] ?? item.name.en}</strong>
                      <small>{operationalValueLabel(item.scopeType, ar)}</small>
                    </span>
                  </label>
                ))}
              </div>
            </fieldset>
          </div>
          <div className="users-create-card__actions">
            <button type="submit">{ar ? "إنشاء" : "Create"}</button>
          </div>
        </form>
      ) : null}
      <div className="users-layout">
        <section
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          className="users-state"
          role={isErrorState(state.kind) ? "alert" : "status"}
        >
          <h2>
            {state.kind === "success" && visibleUsers.length === 0
              ? message("filtered-empty", ar)
              : message(state.kind, ar)}
          </h2>
          {state.kind === "success" ? (
            visibleUsers.length === 0 ? (
              <div className="users-filter-empty">
                <span aria-hidden="true">⌕</span>
                <p>
                  {ar
                    ? "جرّب توسيع معايير البحث أو إعادة ضبط المرشحات."
                    : "Try broadening the criteria or reset the filters."}
                </p>
              </div>
            ) : (
              <ul className="users-list">
                {visibleUsers.map((user) => (
                  <li key={user.id}>
                    <strong>{user.displayName}</strong>
                    <dl>
                      <div>
                        <dt>{ar ? "التواصل" : "Contact"}</dt>
                        <dd>
                          <bdi>
                            {user.maskedEmail ?? user.maskedPhone ?? "—"}
                          </bdi>
                        </dd>
                      </div>
                      <div>
                        <dt>{ar ? "النوع" : "Type"}</dt>
                        <dd>{userTypeLabel(user.userType, ar)}</dd>
                      </div>
                      <div>
                        <dt>{ar ? "الحالة" : "Status"}</dt>
                        <dd>{userStatusLabel(user.status, ar)}</dd>
                      </div>
                      <div>
                        <dt>{ar ? "المصادقة المتعددة" : "MFA"}</dt>
                        <dd>
                          {user.mfaEnabled == null
                            ? "—"
                            : user.mfaEnabled
                              ? ar
                                ? "مفعلة"
                                : "Enabled"
                              : ar
                                ? "غير مفعلة"
                                : "Disabled"}
                        </dd>
                      </div>
                      <div>
                        <dt>{ar ? "المعرّف" : "Identifier"}</dt>
                        <dd>
                          <bdi>{user.id}</bdi>
                        </dd>
                      </div>
                      <div>
                        <dt>{ar ? "آخر دخول" : "Last login"}</dt>
                        <dd>{formatInstant(user.lastLoginAt, locale)}</dd>
                      </div>
                      <div>
                        <dt>{ar ? "الجلسات" : "Sessions"}</dt>
                        <dd>{user.activeSessionCount}</dd>
                      </div>
                      <div>
                        <dt>{ar ? "الحساب" : "Account"}</dt>
                        <dd>
                          {user.accountLocked
                            ? ar
                              ? "مقفل"
                              : "Locked"
                            : ar
                              ? "غير مقفل"
                              : "Unlocked"}
                        </dd>
                      </div>
                      <div>
                        <dt>{ar ? "الأدوار" : "Roles"}</dt>
                        <dd>
                          {user.roleCodes.length === 0
                            ? "—"
                            : user.roleCodes.join(", ")}
                        </dd>
                      </div>
                    </dl>
                    {user.technicalRole ? (
                      <p className="user-privilege-warning">
                        {ar
                          ? "دور تقني: لا يمنح موارد بشرية أو رواتب أو مالية."
                          : "Technical role: does not grant HR, payroll, or finance access."}
                      </p>
                    ) : null}
                    <div className="user-actions">
                      {onOpenDetail ? (
                        <button
                          onClick={() => {
                            onOpenDetail(user.id, user.displayName);
                          }}
                          type="button"
                        >
                          {ar ? "التفاصيل" : "Detail"}
                        </button>
                      ) : null}
                      {onPreview ? (
                        <button
                          onClick={() => {
                            onPreview(user.id, user.displayName);
                          }}
                          type="button"
                        >
                          {ar ? "الوصول الفعلي" : "Effective access"}
                        </button>
                      ) : null}
                      {canManage ? (
                        <>
                          <button
                            onClick={() => {
                              void (async () => {
                                const n = await requestTextInput(
                                  "Display name",
                                  user.displayName,
                                );
                                if (n) onUpdate?.(user.id, n);
                              })();
                            }}
                            type="button"
                          >
                            {ar ? "تحديث" : "Update"}
                          </button>
                          {user.status === "DISABLED" ? (
                            <button
                              onClick={() => {
                                void (async () => {
                                  if (
                                    await requestConfirmation({
                                      title: ar
                                        ? "تفعيل المستخدم"
                                        : "Activate user",
                                      consequence:
                                        highPrivilegeAssignmentConsequence(
                                          locale,
                                        ),
                                    })
                                  )
                                    onActivate?.(user.id);
                                })();
                              }}
                              type="button"
                            >
                              {ar ? "تفعيل" : "Activate"}
                            </button>
                          ) : (
                            <button
                              disabled={isSelf(currentUserId, user.id)}
                              onClick={() => {
                                if (isSelf(currentUserId, user.id)) return;
                                void requestConfirmation({
                                  title: ar ? "تعطيل المستخدم" : "Disable user",
                                  consequence: ar
                                    ? "سيفقد المستخدم الوصول فوراً وتُلغى جلساته. العملية تُسجل."
                                    : "The user will immediately lose access and their sessions will be revoked. This is audited.",
                                  reason: {
                                    label: ar ? "السبب" : "Reason",
                                    required: true,
                                    minimumLength: 3,
                                  },
                                  execute: (reason) =>
                                    Promise.resolve(
                                      onDisable?.(user.id, reason),
                                    ),
                                });
                              }}
                              type="button"
                            >
                              {ar ? "تعطيل" : "Disable"}
                            </button>
                          )}
                          <button
                            onClick={() => {
                              setAccessAction({ action: "assign-role", user });
                            }}
                            type="button"
                          >
                            {ar ? "تعيين دور" : "Assign role"}
                          </button>
                          <button
                            disabled={isSelf(currentUserId, user.id)}
                            onClick={() => {
                              const decision = criticalAccessDecision({
                                action: "remove-role",
                                actorUserId: currentUserId ?? "",
                                targetUserId: user.id,
                                backendConfirmsCriticalAdminRemains: true,
                              });
                              if (!decision.allowed) return;
                              setAccessAction({ action: "remove-role", user });
                            }}
                            type="button"
                          >
                            {ar ? "إزالة دور" : "Remove role"}
                          </button>
                          <button
                            onClick={() => {
                              onListSessions?.(user.id, user.displayName);
                            }}
                            type="button"
                          >
                            {ar ? "الجلسات" : "Sessions"}
                          </button>
                          <button
                            onClick={() => {
                              void (async () => {
                                if (
                                  await requestConfirmation({
                                    title: ar
                                      ? "إلغاء كل الجلسات"
                                      : "Revoke all sessions",
                                    consequence: ar
                                      ? "ستُلغى جلسات التحديث فوراً. العملية تُسجل دون تسجيل بيانات التواصل."
                                      : "All refresh sessions will be revoked immediately. The audit event records identifiers only, not contact data.",
                                  })
                                )
                                  onRevoke?.(user.id);
                              })();
                            }}
                            type="button"
                          >
                            Revoke sessions
                          </button>
                        </>
                      ) : null}
                      {canManageScopes ? (
                        <>
                          <button
                            onClick={() => {
                              setAccessAction({ action: "assign-scope", user });
                            }}
                            type="button"
                          >
                            {ar ? "تعيين نطاق" : "Assign scope"}
                          </button>
                          <button
                            disabled={isSelf(currentUserId, user.id)}
                            onClick={() => {
                              const decision = criticalAccessDecision({
                                action: "remove-scope",
                                actorUserId: currentUserId ?? "",
                                targetUserId: user.id,
                                backendConfirmsCriticalAdminRemains: true,
                              });
                              if (!decision.allowed) return;
                              setAccessAction({ action: "remove-scope", user });
                            }}
                            type="button"
                          >
                            {ar ? "إزالة نطاق" : "Remove scope"}
                          </button>
                        </>
                      ) : null}
                    </div>
                  </li>
                ))}
              </ul>
            )
          ) : state.kind === "disabled" ? (
            <p>
              {ar
                ? "لا يتم تحميل بيانات المستخدمين حتى اكتمال عقد الجلسة وتفعيل الوحدة."
                : "User data is not loaded until the session contract and module activation are complete."}
            </p>
          ) : null}
        </section>
      </div>
      <UserInspector
        access={access}
        detail={detail}
        inspector={inspector}
        locale={locale}
        onClose={onCloseInspector}
        onRetry={onRetryInspector}
        roleCatalogue={roleCatalogue}
        scopeCatalogue={scopeCatalogue}
        sessions={sessions}
      />
      {accessAction ? (
        <UserAccessActionDialog
          action={accessAction.action}
          locale={locale}
          onClose={() => {
            setAccessAction(null);
          }}
          onSubmit={(selectionId) => {
            const { action, user } = accessAction;
            if (action === "assign-role") onAssignRole?.(user.id, selectionId);
            else if (action === "remove-role")
              onRemoveRole?.(user.id, selectionId);
            else if (action === "assign-scope")
              onAssignScope?.(user.id, selectionId);
            else onRemoveScope?.(user.id, selectionId);
            setAccessAction(null);
          }}
          roleCatalogue={roleCatalogue}
          scopeCatalogue={scopeCatalogue}
          user={accessAction.user}
        />
      ) : null}
    </section>
  );
}

function UserInspector({
  access,
  detail,
  inspector,
  locale,
  onClose,
  onRetry,
  roleCatalogue,
  scopeCatalogue,
  sessions,
}: {
  readonly access: EffectiveAccess | null;
  readonly detail: UserDirectoryRow | null;
  readonly inspector: UserInspectorState | null;
  readonly locale: "ar" | "en";
  readonly onClose: (() => void) | undefined;
  readonly onRetry: (() => void) | undefined;
  readonly roleCatalogue: readonly RoleListItem[];
  readonly scopeCatalogue: readonly AccessScopeListItem[];
  readonly sessions: readonly UserSessionRow[];
}) {
  if (inspector === null) return null;
  const ar = locale === "ar";
  const title = inspectorTitle(inspector.view, ar);
  return (
    <UserDialog
      className="user-inspector"
      closeLabel={ar ? "إغلاق" : "Close"}
      label={`${title}: ${inspector.userLabel}`}
      onClose={onClose ?? (() => undefined)}
      title={title}
      userLabel={inspector.userLabel}
    >
      <section aria-busy={inspector.status === "loading"}>
        {inspector.status === "loading" ? (
          <p role="status">{ar ? "جارٍ تحميل البيانات" : "Loading data"}</p>
        ) : inspector.status === "error" ? (
          <div className="user-inspector__feedback" role="alert">
            <p>
              {ar
                ? "تعذر تحميل هذه البيانات. حاول مرة أخرى."
                : "This information could not be loaded. Try again."}
            </p>
            {onRetry ? (
              <button onClick={onRetry} type="button">
                {ar ? "إعادة المحاولة" : "Retry"}
              </button>
            ) : null}
          </div>
        ) : inspector.view === "detail" && detail ? (
          <UserDetail
            detail={detail}
            locale={locale}
            roleCatalogue={roleCatalogue}
            scopeCatalogue={scopeCatalogue}
          />
        ) : inspector.view === "access" && access ? (
          <EffectiveAccessDetail
            access={access}
            locale={locale}
            scopeCatalogue={scopeCatalogue}
          />
        ) : inspector.view === "sessions" ? (
          <SessionDetail ar={ar} sessions={sessions} />
        ) : (
          <p role="alert">
            {ar
              ? "استجاب الخادم دون البيانات المطلوبة."
              : "The server responded without the requested information."}
          </p>
        )}
      </section>
    </UserDialog>
  );
}

function UserDetail({
  detail,
  locale,
  roleCatalogue,
  scopeCatalogue,
}: {
  readonly detail: UserDirectoryRow;
  readonly locale: "ar" | "en";
  readonly roleCatalogue: readonly RoleListItem[];
  readonly scopeCatalogue: readonly AccessScopeListItem[];
}) {
  const ar = locale === "ar";
  return (
    <div className="user-detail">
      <section className="user-inspector-section">
        <h3>{ar ? "بيانات الحساب" : "Account information"}</h3>
        <dl className="user-detail__facts">
          <div>
            <dt>{ar ? "الاسم" : "Name"}</dt>
            <dd>{detail.displayName}</dd>
          </div>
          <div>
            <dt>{ar ? "الحالة" : "Status"}</dt>
            <dd>{userStatusLabel(detail.status, ar)}</dd>
          </div>
          <div>
            <dt>{ar ? "البريد الإلكتروني" : "Email"}</dt>
            <dd>
              <bdi>{detail.maskedEmail ?? "—"}</bdi>
            </dd>
          </div>
          <div>
            <dt>{ar ? "رقم الجوال" : "Mobile number"}</dt>
            <dd>
              <bdi>{detail.maskedPhone ?? "—"}</bdi>
            </dd>
          </div>
          <div>
            <dt>{ar ? "آخر دخول" : "Last login"}</dt>
            <dd>{formatInstant(detail.lastLoginAt, locale)}</dd>
          </div>
          <div>
            <dt>{ar ? "الجلسات النشطة" : "Active sessions"}</dt>
            <dd>{detail.activeSessionCount}</dd>
          </div>
        </dl>
      </section>
      <UserRepresentationList
        emptyLabel={ar ? "لا توجد أدوار معينة" : "No assigned roles"}
        items={detail.roleCodes.map((code) =>
          roleRepresentation(code, roleCatalogue, locale),
        )}
        title={ar ? "الأدوار" : "Roles"}
      />
      <UserRepresentationList
        emptyLabel={ar ? "لا توجد نطاقات معينة" : "No assigned scopes"}
        items={detail.assignedScopes.map((assigned) =>
          scopeRepresentation(
            assigned.type,
            assigned.resourceId,
            scopeCatalogue,
            locale,
          ),
        )}
        title={ar ? "النطاقات" : "Scopes"}
      />
      {detail.technicalRole ? (
        <p className="user-privilege-warning">
          {ar
            ? "دور تقني: لا يمنح موارد بشرية أو رواتب أو مالية."
            : "Technical role: does not grant HR, payroll, or finance access."}
        </p>
      ) : null}
    </div>
  );
}

function EffectiveAccessDetail({
  access,
  locale,
  scopeCatalogue,
}: {
  readonly access: EffectiveAccess;
  readonly locale: "ar" | "en";
  readonly scopeCatalogue: readonly AccessScopeListItem[];
}) {
  const ar = locale === "ar";
  return (
    <div className="users-secondary-card">
      <h3>{ar ? "الصلاحيات" : "Permissions"}</h3>
      {access.effectivePermissions.length === 0 ? (
        <p>{ar ? "لا توجد صلاحيات فعالة" : "No effective permissions"}</p>
      ) : (
        <ul>
          {access.effectivePermissions.map((permission) => (
            <li key={permission}>{permission}</li>
          ))}
        </ul>
      )}
      <h3>{ar ? "النطاقات" : "Scopes"}</h3>
      {access.resolvedScopes.length === 0 ? (
        <p>{ar ? "لا توجد نطاقات محلولة" : "No resolved scopes"}</p>
      ) : (
        <ul>
          {access.resolvedScopes.map((resolvedScope) => (
            <li key={`${resolvedScope.type}:${resolvedScope.resourceId}`}>
              {scopeRepresentation(
                resolvedScope.type,
                resolvedScope.resourceId,
                scopeCatalogue,
                locale,
              )}
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}

function SessionDetail({
  ar,
  sessions,
}: {
  readonly ar: boolean;
  readonly sessions: readonly UserSessionRow[];
}) {
  return (
    <div className="users-secondary-card">
      {sessions.length === 0 ? (
        <p role="status">{ar ? "لا توجد جلسات نشطة" : "No active sessions"}</p>
      ) : (
        <ul>
          {sessions.map((session) => (
            <li key={session.id}>
              {ar ? "جلسة نشطة" : "Active session"} · {session.issuedAt}
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}

function UserDialog({
  children,
  className,
  closeLabel,
  label,
  onClose,
  title,
  userLabel,
}: {
  readonly children: ReactNode;
  readonly className?: string;
  readonly closeLabel: string;
  readonly label: string;
  readonly onClose: () => void;
  readonly title: string;
  readonly userLabel: string;
}) {
  const titleId = useId();
  const dialogRef = useFocusLayer<HTMLDivElement>(onClose);
  return (
    <div className="user-dialog-layer">
      <div
        aria-label={label}
        aria-modal="true"
        className={["user-dialog", className].filter(Boolean).join(" ")}
        ref={dialogRef}
        role="dialog"
        tabIndex={-1}
      >
        <header className="user-dialog__header">
          <div>
            <span>{userLabel}</span>
            <h2 id={titleId}>{title}</h2>
          </div>
          <button
            aria-label={closeLabel}
            className="user-dialog__close"
            onClick={onClose}
            type="button"
          >
            <span aria-hidden="true">×</span>
          </button>
        </header>
        <div className="user-dialog__body">{children}</div>
      </div>
    </div>
  );
}

function UserAccessActionDialog({
  action,
  locale,
  onClose,
  onSubmit,
  roleCatalogue,
  scopeCatalogue,
  user,
}: {
  readonly action: UserAccessAction;
  readonly locale: "ar" | "en";
  readonly onClose: () => void;
  readonly onSubmit: (selectionId: string) => void;
  readonly roleCatalogue: readonly RoleListItem[];
  readonly scopeCatalogue: readonly AccessScopeListItem[];
  readonly user: UserDirectoryRow;
}) {
  const ar = locale === "ar";
  const [selectionId, setSelectionId] = useState("");
  const options = accessActionOptions(
    action,
    user,
    roleCatalogue,
    scopeCatalogue,
    locale,
  );
  const title = accessActionTitle(action, ar);
  const isRoleAction = action.endsWith("role");
  return (
    <UserDialog
      className="user-access-action-dialog"
      closeLabel={ar ? "إغلاق" : "Close"}
      label={`${title}: ${user.displayName}`}
      onClose={onClose}
      title={title}
      userLabel={user.displayName}
    >
      <form
        className="user-access-action-form"
        onSubmit={(event) => {
          event.preventDefault();
          if (selectionId !== "") onSubmit(selectionId);
        }}
      >
        <p className="user-access-action-form__supporting">
          {isRoleAction
            ? highPrivilegeAssignmentConsequence(locale)
            : ar
              ? "اختر نطاق الوصول بالاسم والنوع. سيُسجل هذا التغيير في سجل التدقيق."
              : "Select the access scope by name and type. This change will be audited."}
        </p>
        <fieldset className="user-selection-fieldset">
          <legend>
            {isRoleAction
              ? ar
                ? "الأدوار المتاحة"
                : "Available roles"
              : ar
                ? "النطاقات المتاحة"
                : "Available scopes"}
          </legend>
          {options.length === 0 ? (
            <p role="status">
              {ar
                ? "لا توجد خيارات متاحة لهذا الإجراء."
                : "No options are available for this action."}
            </p>
          ) : (
            <div className="user-selection-list">
              {options.map((option) => {
                const selected = selectionId === option.id;
                return (
                  <label
                    className="user-selection-option"
                    data-selected={selected}
                    key={option.id}
                  >
                    <input
                      aria-label={`${option.label} · ${option.supporting}`}
                      checked={selected}
                      className="user-selection-option__input"
                      name="access-selection"
                      onChange={() => {
                        setSelectionId(option.id);
                      }}
                      type="radio"
                      value={option.id}
                    />
                    <span
                      aria-hidden="true"
                      className="user-selection-option__control"
                    />
                    <span className="user-selection-option__content">
                      <strong>{option.label}</strong>
                      <small>{option.supporting}</small>
                    </span>
                  </label>
                );
              })}
            </div>
          )}
        </fieldset>
        <footer className="user-dialog__actions">
          <button
            className="user-dialog__button--tonal"
            onClick={onClose}
            type="button"
          >
            {ar ? "إلغاء" : "Cancel"}
          </button>
          <button
            className="user-dialog__button--primary"
            disabled={selectionId === ""}
            type="submit"
          >
            {accessActionSubmitLabel(action, ar)}
          </button>
        </footer>
      </form>
    </UserDialog>
  );
}

function UserRepresentationList({
  emptyLabel,
  items,
  title,
}: {
  readonly emptyLabel: string;
  readonly items: readonly string[];
  readonly title: string;
}) {
  return (
    <section className="user-inspector-section">
      <h3>{title}</h3>
      {items.length === 0 ? (
        <p>{emptyLabel}</p>
      ) : (
        <ul className="user-representation-list">
          {items.map((item) => (
            <li key={item}>{item}</li>
          ))}
        </ul>
      )}
    </section>
  );
}

interface UserAccessOption {
  readonly id: string;
  readonly label: string;
  readonly supporting: string;
}

function accessActionOptions(
  action: UserAccessAction,
  user: UserDirectoryRow,
  roleCatalogue: readonly RoleListItem[],
  scopeCatalogue: readonly AccessScopeListItem[],
  locale: "ar" | "en",
): readonly UserAccessOption[] {
  if (action.endsWith("role")) {
    const assigned = new Set(user.roleCodes);
    return roleCatalogue
      .filter((role) =>
        action === "assign-role"
          ? role.status === "ACTIVE" && !assigned.has(role.code)
          : assigned.has(role.code),
      )
      .map((role) => ({
        id: role.id,
        label: localizedName(role.name, locale, role.code),
        supporting: role.code,
      }))
      .sort((left, right) => left.label.localeCompare(right.label, locale));
  }
  const assigned = new Set(user.assignedScopes.map((scope) => scope.id));
  return scopeCatalogue
    .filter((scope) =>
      action === "assign-scope"
        ? !assigned.has(scope.accessScopeId)
        : assigned.has(scope.accessScopeId),
    )
    .map((scope) => ({
      id: scope.accessScopeId,
      label: localizedName(
        scope.name,
        locale,
        scopeTypeDetails(scope.scopeType, locale).label,
      ),
      supporting: scopeTypeDetails(scope.scopeType, locale).label,
    }))
    .sort((left, right) => left.label.localeCompare(right.label, locale));
}

function roleRepresentation(
  code: string,
  catalogue: readonly RoleListItem[],
  locale: "ar" | "en",
): string {
  const role = catalogue.find((candidate) => candidate.code === code);
  if (!role) return code;
  return `${localizedName(role.name, locale, code)} · ${code}`;
}

function scopeRepresentation(
  type: AccessScopeListItem["scopeType"],
  resourceId: string,
  catalogue: readonly AccessScopeListItem[],
  locale: "ar" | "en",
): string {
  const typeLabel = scopeTypeDetails(type, locale).label;
  const scope = catalogue.find(
    (candidate) =>
      candidate.scopeType === type && candidate.targetId === resourceId,
  );
  return scope
    ? `${localizedName(scope.name, locale, typeLabel)} · ${typeLabel}`
    : locale === "ar"
      ? `${typeLabel} · اسم النطاق غير متاح`
      : `${typeLabel} · Scope name unavailable`;
}

function localizedName(
  name: Readonly<{ en: string; ar: string | null }>,
  locale: "ar" | "en",
  fallback: string,
): string {
  const localized = (locale === "ar" ? name.ar : name.en)?.trim();
  if (localized) return localized;
  const english = name.en.trim();
  return english !== "" ? english : fallback;
}

function userStatusLabel(status: UserDirectoryRow["status"], ar: boolean) {
  if (status === "ACTIVE") return ar ? "نشط" : "Active";
  return ar ? "معطل" : "Disabled";
}

function userTypeLabel(type: UserDirectoryRow["userType"], ar: boolean) {
  const labels = {
    INTERNAL: ["داخلي", "Internal"],
    CUSTOMER: ["عميل", "Customer"],
    EMPLOYEE: ["موظف", "Employee"],
    APPLICANT: ["متقدم", "Applicant"],
    SYSTEM: ["نظام", "System"],
  } as const;
  return labels[type][ar ? 0 : 1];
}

function roleFilterLabel(
  code: string,
  catalogue: readonly RoleListItem[],
  locale: "ar" | "en",
): string {
  const role = catalogue.find((item) => item.code === code);
  return role ? `${localizedName(role.name, locale, code)} · ${code}` : code;
}

function accessActionTitle(action: UserAccessAction, ar: boolean): string {
  const titles = {
    "assign-role": ["تعيين دور", "Assign role"],
    "remove-role": ["إزالة دور", "Remove role"],
    "assign-scope": ["تعيين نطاق", "Assign scope"],
    "remove-scope": ["إزالة نطاق", "Remove scope"],
  } as const;
  return titles[action][ar ? 0 : 1];
}

function accessActionSubmitLabel(action: UserAccessAction, ar: boolean) {
  const labels = {
    "assign-role": ["تعيين الدور", "Assign role"],
    "remove-role": ["إزالة الدور", "Remove role"],
    "assign-scope": ["تعيين النطاق", "Assign scope"],
    "remove-scope": ["إزالة النطاق", "Remove scope"],
  } as const;
  return labels[action][ar ? 0 : 1];
}

function inspectorTitle(view: UserInspectorView, ar: boolean): string {
  const titles = {
    detail: ["تفاصيل المستخدم", "User detail"],
    access: ["الوصول الفعلي", "Effective access"],
    sessions: ["الجلسات النشطة", "Active sessions"],
  } as const;
  return titles[view][ar ? 0 : 1];
}

function message(kind: UsersState["kind"], ar: boolean): string {
  const messages = {
    disabled: ["إدارة المستخدمين غير متاحة", "User management is unavailable"],
    loading: ["جارٍ تحميل المستخدمين", "Loading users"],
    empty: ["لا يوجد مستخدمون", "No users"],
    "filtered-empty": ["لا توجد نتائج مطابقة", "No matching users"],
    "permission-limited": ["الوصول غير متاح", "User access is unavailable"],
    validation: ["تعذر التحقق من البيانات", "User validation failed"],
    conflict: ["تغير المستخدم على الخادم", "User changed on the server"],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": [
      "خدمة المستخدمين غير متاحة",
      "User service is unavailable",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    submitting: ["جارٍ حفظ المستخدم", "Saving user"],
    "not-found": ["الصفحة غير متاحة", "Page unavailable"],
    success: ["دليل المستخدمين", "User directory"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function formatInstant(value: string | null, locale: "ar" | "en"): string {
  if (value == null) return "—";
  try {
    return formatRiyadhInstant(parseUtcInstant(value), locale);
  } catch {
    return "—";
  }
}

function isSelf(actorUserId: string | null, targetUserId: string): boolean {
  return actorUserId !== null && actorUserId === targetUserId;
}

function isErrorState(kind: UsersState["kind"]): boolean {
  return [
    "validation",
    "conflict",
    "rate-limited",
    "integration-error",
    "offline",
    "not-found",
  ].includes(kind);
}

export default UsersPage;
