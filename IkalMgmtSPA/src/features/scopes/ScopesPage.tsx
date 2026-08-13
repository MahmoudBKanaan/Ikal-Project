import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import type { ScopesState } from "./model";
import type { EffectiveAccess } from "@features/users/api";

export function ScopesPage({
  locale,
  scope,
  state = { kind: "disabled" },
  mayManage = false,
  access = null,
  onAssign,
  onRemove,
  onPreview,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: ScopesState;
  readonly mayManage?: boolean;
  readonly access?: EffectiveAccess | null;
  readonly onAssign?: (u: string, s: string) => void;
  readonly onRemove?: (u: string, s: string) => void;
  readonly onPreview?: (u: string) => void;
}) {
  const ar = locale === "ar";
  void scope;
  return (
    <section aria-labelledby="scopes-title" className="scopes-page">
      <PageMeta
        breadcrumbs={
          ar ? ["الرئيسية", "نطاقات الصلاحيات"] : ["Home", "Permission scopes"]
        }
        title={ar ? "نطاقات الصلاحيات" : "Permission scopes"}
      />
      <h1 id="scopes-title">{ar ? "نطاقات الصلاحيات" : "Permission scopes"}</h1>
      <div className="scopes-layout">
        <section
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          className="scopes-state"
          role={isErrorState(state.kind) ? "alert" : "status"}
        >
          <h2>{message(state.kind, ar)}</h2>
          {state.kind === "success" ? (
            <ul className="scopes-list">
              {state.scopes.map((item) => (
                <li key={item.accessScopeId}>
                  <strong>
                    {ar ? (item.name.ar ?? item.name.en) : item.name.en}
                  </strong>
                  <dl>
                    <div>
                      <dt>{ar ? "نوع النطاق" : "Scope type"}</dt>
                      <dd>
                        <bdi>{item.scopeType}</bdi>
                      </dd>
                    </div>
                    <div>
                      <dt>{ar ? "معرّف الهدف" : "Target identifier"}</dt>
                      <dd>
                        <bdi>{item.targetId}</bdi>
                      </dd>
                    </div>
                    <div>
                      <dt>
                        {ar ? "معرّف نطاق الوصول" : "Access-scope identifier"}
                      </dt>
                      <dd>
                        <bdi>{item.accessScopeId}</bdi>
                      </dd>
                    </div>
                  </dl>
                  {mayManage ? (
                    <div>
                      <button
                        type="button"
                        onClick={() => {
                          const u = window.prompt("User ID");
                          if (u && window.confirm("Assign scope?"))
                            onAssign?.(u, item.accessScopeId);
                        }}
                      >
                        Assign to user
                      </button>
                      <button
                        type="button"
                        onClick={() => {
                          const u = window.prompt("User ID");
                          if (u && window.confirm("Remove scope?"))
                            onRemove?.(u, item.accessScopeId);
                        }}
                      >
                        Remove from user
                      </button>
                    </div>
                  ) : null}
                </li>
              ))}
            </ul>
          ) : (
            <p>
              {ar
                ? "لا يتم تحميل نطاقات الصلاحيات حتى اكتمال عقد الجلسة وتفعيل الوحدة."
                : "Permission scopes are not loaded until the session contract and module activation are complete."}
            </p>
          )}
        </section>
        <aside
          aria-label={
            ar
              ? "حالة عقد نطاقات الصلاحيات"
              : "Permission-scope contract status"
          }
          className="scopes-contract"
        >
          <h2>{ar ? "حالة التفعيل" : "Activation status"}</h2>
          <p>{ar ? "موقوفة بأمان" : "Safely disabled"}</p>
        </aside>
      </div>
      {onPreview ? (
        <button
          type="button"
          onClick={() => {
            const u = window.prompt("User ID");
            if (u) onPreview(u);
          }}
        >
          {ar ? "معاينة الوصول الفعلي" : "Preview effective access"}
        </button>
      ) : null}
      {access ? (
        <aside>
          <h2>Effective access</h2>
          <ul>
            {access.effectivePermissions.map((p) => (
              <li key={p}>{p}</li>
            ))}
          </ul>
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

function message(kind: ScopesState["kind"], ar: boolean): string {
  const messages = {
    disabled: ["إدارة النطاقات غير متاحة", "Scope management is unavailable"],
    loading: ["جارٍ تحميل النطاقات", "Loading scopes"],
    empty: ["لا توجد نطاقات", "No scopes"],
    "filtered-empty": ["لا توجد نتائج مطابقة", "No matching scopes"],
    "permission-limited": ["الوصول غير متاح", "Scope access is unavailable"],
    validation: ["تعذر التحقق من النطاق", "Scope validation failed"],
    conflict: ["تغير النطاق على الخادم", "Scope changed on the server"],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": [
      "خدمة النطاقات غير متاحة",
      "Scope service is unavailable",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    submitting: ["جارٍ حفظ النطاق", "Saving scope"],
    "not-found": ["الصفحة غير متاحة", "Page unavailable"],
    success: ["دليل نطاقات الصلاحيات", "Permission-scope catalogue"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function isErrorState(kind: ScopesState["kind"]): boolean {
  return [
    "validation",
    "conflict",
    "rate-limited",
    "integration-error",
    "offline",
    "not-found",
  ].includes(kind);
}

export default ScopesPage;
