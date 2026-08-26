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
import type { UserDirectoryRow, UserSessionRow, UsersState } from "./model";
import type { EffectiveAccess, ProvisionInternalUserRequest } from "./api";
import { highPrivilegeAssignmentConsequence } from "./privilege-policy";
import { criticalAccessDecision } from "./critical-access-safety";

export function UsersPage({
  locale,
  scope,
  state = { kind: "disabled" },
  access = null,
  detail = null,
  sessions = [],
  canManage = false,
  canManageScopes = false,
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
  readonly currentUserId?: string | null;
  readonly onCreate?: (body: ProvisionInternalUserRequest) => void;
  readonly onUpdate?: (id: string, name: string) => void;
  readonly onDisable?: (id: string, reason: string) => void;
  readonly onActivate?: (id: string) => void;
  readonly onAssignRole?: (u: string, r: string) => void;
  readonly onRemoveRole?: (u: string, r: string) => void;
  readonly onAssignScope?: (u: string, s: string) => void;
  readonly onRemoveScope?: (u: string, s: string) => void;
  readonly onPreview?: (id: string) => void;
  readonly onRevoke?: (id: string) => void;
  readonly onOpenDetail?: (id: string) => void;
  readonly onListSessions?: (id: string) => void;
}) {
  const ar = locale === "ar";
  const formText = (data: FormData, key: string) => {
    const value = data.get(key);
    return typeof value === "string" ? value : "";
  };
  void scope;
  return (
    <section aria-labelledby="users-title" className="users-page">
      <PageMeta
        breadcrumbs={ar ? ["الرئيسية", "المستخدمون"] : ["Home", "Users"]}
        title={ar ? "المستخدمون" : "Users"}
      />
      <h1 id="users-title">{ar ? "المستخدمون" : "Users"}</h1>
      {canManage ? (
        <form
          onSubmit={(e) => {
            e.preventDefault();
            const d = new FormData(e.currentTarget);
            onCreate?.({
              email: formText(d, "email"),
              displayName: formText(d, "name"),
              userType: "INTERNAL",
              temporaryPassword: formText(d, "password"),
            });
          }}
        >
          <h2>{ar ? "إنشاء مستخدم داخلي" : "Create internal user"}</h2>
          <p>
            {ar
              ? "يُنشأ حساب تسجيل الدخول في موفر الهوية، ويجب تغيير كلمة المرور المؤقتة عند أول دخول."
              : "Creates the sign-in identity in the identity provider. The temporary password must be changed at first sign-in."}
          </p>
          <input name="email" type="email" required placeholder="Email" />
          <input name="name" required placeholder="Display name" />
          <input
            name="password"
            type="password"
            autoComplete="new-password"
            required
            minLength={8}
            maxLength={1024}
            placeholder="Temporary password"
          />
          <button type="submit">{ar ? "إنشاء" : "Create"}</button>
        </form>
      ) : null}
      <div className="users-layout">
        <section
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          className="users-state"
          role={isErrorState(state.kind) ? "alert" : "status"}
        >
          <h2>{message(state.kind, ar)}</h2>
          {state.kind === "success" ? (
            <ul className="users-list">
              {state.users.map((user) => (
                <li key={user.id}>
                  <strong>{user.displayName}</strong>
                  <dl>
                    <div>
                      <dt>{ar ? "التواصل" : "Contact"}</dt>
                      <dd>
                        <bdi>{user.maskedEmail ?? user.maskedPhone ?? "—"}</bdi>
                      </dd>
                    </div>
                    <div>
                      <dt>{ar ? "النوع" : "Type"}</dt>
                      <dd>{user.userType}</dd>
                    </div>
                    <div>
                      <dt>{ar ? "الحالة" : "Status"}</dt>
                      <dd>{user.status}</dd>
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
                        onClick={async () => {
                          onOpenDetail(user.id);
                        }}
                        type="button"
                      >
                        {ar ? "التفاصيل" : "Detail"}
                      </button>
                    ) : null}
                    {onPreview ? (
                      <button
                        onClick={async () => {
                          onPreview(user.id);
                        }}
                        type="button"
                      >
                        {ar ? "الوصول الفعلي" : "Effective access"}
                      </button>
                    ) : null}
                    {canManage ? (
                      <>
                        <button
                          onClick={async () => {
                            const n = await requestTextInput(
                              "Display name",
                              user.displayName,
                            );
                            if (n) onUpdate?.(user.id, n);
                          }}
                          type="button"
                        >
                          {ar ? "تحديث" : "Update"}
                        </button>
                        {user.status === "DISABLED" ? (
                          <button
                            onClick={async () => {
                              if (
                                await requestConfirmation({
                                  title: ar ? "تفعيل المستخدم" : "Activate user",
                                  consequence:
                                    highPrivilegeAssignmentConsequence(locale),
                                })
                              )
                                onActivate?.(user.id);
                            }}
                            type="button"
                          >
                            {ar ? "تفعيل" : "Activate"}
                          </button>
                        ) : (
                          <button
                            disabled={isSelf(currentUserId, user.id)}
                            onClick={async () => {
                              if (isSelf(currentUserId, user.id)) return;
                              await requestConfirmation({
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
                                  Promise.resolve(onDisable?.(user.id, reason)),
                              });
                            }}
                            type="button"
                          >
                            {ar ? "تعطيل" : "Disable"}
                          </button>
                        )}
                        <button
                          onClick={async () => {
                            if (
                              !(await requestConfirmation({
                                title: ar ? "تعيين دور" : "Assign role",
                                consequence:
                                  highPrivilegeAssignmentConsequence(locale),
                              }))
                            )
                              return;
                            const id = await requestTextInput("Role ID");
                            if (id) onAssignRole?.(user.id, id);
                          }}
                          type="button"
                        >
                          Assign role
                        </button>
                        <button
                          disabled={isSelf(currentUserId, user.id)}
                          onClick={async () => {
                            const decision = criticalAccessDecision({
                              action: "remove-role",
                              actorUserId: currentUserId ?? "",
                              targetUserId: user.id,
                              backendConfirmsCriticalAdminRemains: true,
                            });
                            if (!decision.allowed) return;
                            if (
                              !(await requestConfirmation({
                                title: ar ? "إزالة الدور" : "Remove role",
                                consequence:
                                  highPrivilegeAssignmentConsequence(locale),
                              }))
                            )
                              return;
                            const id = await requestTextInput("Role ID");
                            if (id) onRemoveRole?.(user.id, id);
                          }}
                          type="button"
                        >
                          Remove role
                        </button>
                        <button
                          onClick={async () => {
                            onListSessions?.(user.id);
                          }}
                          type="button"
                        >
                          {ar ? "الجلسات" : "Sessions"}
                        </button>
                        <button
                          onClick={async () =>
                            (await requestConfirmation({
                              title: ar
                                ? "إلغاء كل الجلسات"
                                : "Revoke all sessions",
                              consequence: ar
                                ? "ستُلغى جلسات التحديث فوراً. العملية تُسجل دون تسجيل بيانات التواصل."
                                : "All refresh sessions will be revoked immediately. The audit event records identifiers only, not contact data.",
                            })) && onRevoke?.(user.id)
                          }
                          type="button"
                        >
                          Revoke sessions
                        </button>
                      </>
                    ) : null}
                    {canManageScopes ? (
                      <>
                        <button
                          onClick={async () => {
                            const id =
                              await requestTextInput("Access scope ID");
                            if (id) onAssignScope?.(user.id, id);
                          }}
                          type="button"
                        >
                          Assign scope
                        </button>
                        <button
                          disabled={isSelf(currentUserId, user.id)}
                          onClick={async () => {
                            const decision = criticalAccessDecision({
                              action: "remove-scope",
                              actorUserId: currentUserId ?? "",
                              targetUserId: user.id,
                              backendConfirmsCriticalAdminRemains: true,
                            });
                            if (!decision.allowed) return;
                            if (
                              !(await requestConfirmation({
                                title: ar ? "إزالة النطاق" : "Remove scope",
                                consequence:
                                  highPrivilegeAssignmentConsequence(locale),
                              }))
                            )
                              return;
                            const id =
                              await requestTextInput("Access scope ID");
                            if (id) onRemoveScope?.(user.id, id);
                          }}
                          type="button"
                        >
                          Remove scope
                        </button>
                      </>
                    ) : null}
                  </div>
                </li>
              ))}
            </ul>
          ) : state.kind === "disabled" ? (
            <p>
              {ar
                ? "لا يتم تحميل بيانات المستخدمين حتى اكتمال عقد الجلسة وتفعيل الوحدة."
                : "User data is not loaded until the session contract and module activation are complete."}
            </p>
          ) : null}
        </section>
        <aside
          aria-label={ar ? "حالة عقد الأمان" : "Security contract status"}
          className="users-contract"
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
      {detail ? (
        <aside className="user-detail">
          <h2>{ar ? "تفاصيل المستخدم" : "User detail"}</h2>
          <bdi>{detail.id}</bdi>
          <p>{detail.displayName}</p>
          <p>{detail.status}</p>
          <p>
            <bdi>{detail.maskedEmail ?? "—"}</bdi>
          </p>
          <p>
            <bdi>{detail.maskedPhone ?? "—"}</bdi>
          </p>
          <p>
            {ar ? "آخر دخول" : "Last login"}:{" "}
            {formatInstant(detail.lastLoginAt, locale)}
          </p>
          <p>
            {ar ? "جلسات نشطة" : "Active sessions"}: {detail.activeSessionCount}
          </p>
          <h3>{ar ? "الأدوار" : "Roles"}</h3>
          <ul>
            {detail.roleCodes.length === 0 ? (
              <li>—</li>
            ) : (
              detail.roleCodes.map((code) => <li key={code}>{code}</li>)
            )}
          </ul>
          <h3>{ar ? "النطاقات" : "Scopes"}</h3>
          <ul>
            {detail.assignedScopes.length === 0 ? (
              <li>—</li>
            ) : (
              detail.assignedScopes.map((assigned) => (
                <li key={assigned.id}>
                  {assigned.type} · <bdi>{assigned.resourceId}</bdi>
                </li>
              ))
            )}
          </ul>
          {detail.technicalRole ? (
            <p className="user-privilege-warning">
              {ar
                ? "دور تقني: لا يمنح موارد بشرية أو رواتب أو مالية."
                : "Technical role: does not grant HR, payroll, or finance access."}
            </p>
          ) : null}
        </aside>
      ) : null}
      {sessions.length > 0 ? (
        <aside>
          <h2>{ar ? "الجلسات النشطة" : "Active sessions"}</h2>
          <ul>
            {sessions.map((session) => (
              <li key={session.id}>
                <bdi>{session.id}</bdi> · {session.issuedAt}
              </li>
            ))}
          </ul>
        </aside>
      ) : null}
      {access ? (
        <aside>
          <h2>{ar ? "معاينة الوصول" : "Effective-access preview"}</h2>
          <bdi>{access.userId}</bdi>
          <h3>Permissions</h3>
          <ul>
            {access.effectivePermissions.map((p) => (
              <li key={p}>{p}</li>
            ))}
          </ul>
          <h3>Scopes</h3>
          <ul>
            {access.resolvedScopes.map((s) => (
              <li key={`${s.type}:${s.resourceId}`}>
                {s.type} · <bdi>{s.resourceId}</bdi>
              </li>
            ))}
          </ul>
        </aside>
      ) : null}
    </section>
  );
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
