import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import type { UsersState } from "./model";
import type { EffectiveAccess, ProvisionInternalUserRequest } from "./api";

export function UsersPage({
  locale,
  scope,
  state = { kind: "disabled" },
  access = null,
  canManage = false,
  canManageScopes = false,
  onCreate,
  onUpdate,
  onDisable,
  onAssignRole,
  onRemoveRole,
  onAssignScope,
  onRemoveScope,
  onPreview,
  onRevoke,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: UsersState;
  readonly access?: EffectiveAccess | null;
  readonly canManage?: boolean;
  readonly canManageScopes?: boolean;
  readonly onCreate?: (body: ProvisionInternalUserRequest) => void;
  readonly onUpdate?: (id: string, name: string) => void;
  readonly onDisable?: (id: string, reason: string) => void;
  readonly onAssignRole?: (u: string, r: string) => void;
  readonly onRemoveRole?: (u: string, r: string) => void;
  readonly onAssignScope?: (u: string, s: string) => void;
  readonly onRemoveScope?: (u: string, s: string) => void;
  readonly onPreview?: (id: string) => void;
  readonly onRevoke?: (id: string) => void;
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
              phone: null,
              userType: "INTERNAL",
              temporaryPassword: formText(d, "password"),
            });
          }}
        >
          <h2>{ar ? "إنشاء مستخدم داخلي" : "Create internal user"}</h2>
          <input name="email" type="email" required placeholder="Email" />
          <input name="name" required placeholder="Display name" />
          <input
            name="password"
            type="password"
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
                  </dl>
                  <div className="user-actions">
                    {onPreview ? (
                      <button
                        onClick={() => {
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
                          onClick={() => {
                            const n = window.prompt(
                              "Display name",
                              user.displayName,
                            );
                            if (n) onUpdate?.(user.id, n);
                          }}
                          type="button"
                        >
                          {ar ? "تحديث" : "Update"}
                        </button>
                        <button
                          onClick={() => {
                            const reason = window.prompt("Reason");
                            if (reason && window.confirm("Disable user?"))
                              onDisable?.(user.id, reason);
                          }}
                          type="button"
                        >
                          {ar ? "تعطيل" : "Disable"}
                        </button>
                        <button
                          onClick={() => {
                            const id = window.prompt("Role ID");
                            if (id) onAssignRole?.(user.id, id);
                          }}
                          type="button"
                        >
                          Assign role
                        </button>
                        <button
                          onClick={() => {
                            const id = window.prompt("Role ID");
                            if (id) onRemoveRole?.(user.id, id);
                          }}
                          type="button"
                        >
                          Remove role
                        </button>
                        <button
                          onClick={() =>
                            window.confirm("Revoke all sessions?") &&
                            onRevoke?.(user.id)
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
                          onClick={() => {
                            const id = window.prompt("Access scope ID");
                            if (id) onAssignScope?.(user.id, id);
                          }}
                          type="button"
                        >
                          Assign scope
                        </button>
                        <button
                          onClick={() => {
                            const id = window.prompt("Access scope ID");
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
          ) : (
            <p>
              {ar
                ? "لا يتم تحميل بيانات المستخدمين حتى اكتمال عقد الجلسة وتفعيل الوحدة."
                : "User data is not loaded until the session contract and module activation are complete."}
            </p>
          )}
        </section>
        <aside
          aria-label={ar ? "حالة عقد الأمان" : "Security contract status"}
          className="users-contract"
        >
          <h2>{ar ? "حالة التفعيل" : "Activation status"}</h2>
          <p>{ar ? "موقوفة بأمان" : "Safely disabled"}</p>
        </aside>
      </div>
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
