import type { EffectiveAccess } from "@features/users/api";
import type { UserDirectoryRow } from "@features/users/model";
import type { CurrentScope } from "@shared/scope/current-scope";
import { requestConfirmation } from "@shared/ui/confirmation-flow";
import { PageMeta } from "@shared/ui/PageMeta";
import {
  hasExactEffectiveScope,
  isExplicitlyAssignableScope,
  scopeTypeDetails,
  supportedScopeTypeDetails,
  type AccessScopeListItem,
  type ScopesState,
} from "./model";

export function ScopesPage({
  locale,
  scope,
  state = { kind: "disabled" },
  mayManage = false,
  mayReadUsers = false,
  users = [],
  selectedUserId = null,
  access = null,
  detail = null,
  onAssign,
  onRemove,
  onPreview,
  onSelect,
  onUserChange,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: ScopesState;
  readonly mayManage?: boolean;
  readonly mayReadUsers?: boolean;
  readonly users?: readonly UserDirectoryRow[];
  readonly selectedUserId?: string | null;
  readonly access?: EffectiveAccess | null;
  readonly detail?: AccessScopeListItem | null;
  readonly onAssign?: (u: string, s: string) => void;
  readonly onRemove?: (u: string, s: string) => void;
  readonly onPreview?: (u: string) => void;
  readonly onSelect?: (id: string) => void;
  readonly onUserChange?: (id: string | null) => void;
}) {
  const ar = locale === "ar";
  const typeReference = supportedScopeTypeDetails(locale);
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
      <p className="scopes-exact-note">
        {ar
          ? "كل نطاق مطابق لنوع ومعرّف واحد. نطاق الشركة أو الكيان القانوني أو العلامة لا يمنح تلقائياً نطاقات الجهات التابعة."
          : "Every grant matches one exact type and identifier. Company, legal-entity, and brand scopes never automatically grant descendant scopes."}
      </p>

      <section
        aria-labelledby="scope-types-title"
        className="scopes-type-reference"
      >
        <h2 id="scope-types-title">
          {ar ? "أنواع النطاقات الثمانية" : "Eight supported scope types"}
        </h2>
        <ul>
          {typeReference.map((type) => (
            <li key={type.type}>
              <strong>{type.label}</strong> <bdi>({type.type})</bdi>
              <p>{type.description}</p>
              <small>
                {type.assignmentMode === "IDENTITY_DERIVED"
                  ? ar
                    ? "مشتق من الهوية — غير قابل للتفويض"
                    : "Identity-derived — not delegable"
                  : ar
                    ? "تعيين صريح قابل للإزالة"
                    : "Explicit removable assignment"}
              </small>
            </li>
          ))}
        </ul>
      </section>

      <section
        aria-labelledby="scope-user-title"
        className="scopes-user-picker"
      >
        <h2 id="scope-user-title">
          {ar ? "مستخدم المعاينة والتعيين" : "Preview and assignment user"}
        </h2>
        {mayReadUsers ? (
          <label className="md-select-control">
            <span className="visually-hidden">{ar ? "المستخدم" : "User"}</span>
            <select
              aria-label={ar ? "المستخدم" : "User"}
              value={selectedUserId ?? ""}
              onChange={(event) =>
                onUserChange?.(event.currentTarget.value || null)
              }
            >
              <option value="">
                {ar ? "المستخدم: اختر مستخدماً" : "User: Select a user"}
              </option>
              {users.map((user) => (
                <option key={user.id} value={user.id}>
                  {user.displayName} · {user.userType} · {user.status}
                </option>
              ))}
            </select>
          </label>
        ) : (
          <p>
            {ar
              ? "يلزم إذن قراءة المستخدمين لمعاينة الوصول أو تغييره."
              : "User-read permission is required to preview or change access."}
          </p>
        )}
        {selectedUserId && onPreview ? (
          <button
            type="button"
            onClick={() => {
              onPreview(selectedUserId);
            }}
          >
            {ar
              ? "تحديث معاينة الوصول الفعلي"
              : "Refresh effective-access preview"}
          </button>
        ) : null}
      </section>

      <div className="scopes-layout">
        <section
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          className="scopes-state"
          role={isErrorState(state.kind) ? "alert" : "status"}
        >
          <h2>{message(state.kind, ar)}</h2>
          {state.kind === "success" ? (
            <ul className="scopes-list">
              {state.scopes.map((item) => {
                const type = scopeTypeDetails(item.scopeType, locale);
                const assigned = hasExactEffectiveScope(
                  access,
                  selectedUserId,
                  item,
                );
                const assignable = isExplicitlyAssignableScope(item.scopeType);
                return (
                  <li key={item.accessScopeId}>
                    <strong>
                      {ar ? (item.name.ar ?? item.name.en) : item.name.en}
                    </strong>
                    <p>
                      {type.label} <bdi>({item.scopeType})</bdi>
                    </p>
                    <p>{type.description}</p>
                    <dl>
                      <div>
                        <dt>{type.targetLabel}</dt>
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
                      <div>
                        <dt>{ar ? "الوصول الفعلي" : "Effective access"}</dt>
                        <dd>
                          {selectedUserId === null ||
                          access?.userId !== selectedUserId
                            ? ar
                              ? "اختر مستخدماً للمعاينة"
                              : "Select a user to preview"
                            : assigned
                              ? ar
                                ? "ممنوح بهذا النطاق المطابق"
                                : "Granted for this exact scope"
                              : ar
                                ? "غير ممنوح لهذا النطاق المطابق"
                                : "Not granted for this exact scope"}
                        </dd>
                      </div>
                    </dl>
                    {onSelect ? (
                      <button
                        type="button"
                        onClick={() => {
                          onSelect(item.accessScopeId);
                        }}
                      >
                        {ar ? "التفاصيل" : "Details"}
                      </button>
                    ) : null}
                    {mayManage && selectedUserId && assignable ? (
                      <button
                        type="button"
                        onClick={() => {
                          void requestConfirmation(
                            ar
                              ? assigned
                                ? "إزالة هذا النطاق المطابق؟ سيتم تسجيل العملية."
                                : "تعيين هذا النطاق المطابق؟ سيتم تسجيل العملية."
                              : assigned
                                ? "Remove this exact scope? The action will be audited."
                                : "Assign this exact scope? The action will be audited.",
                          ).then((confirmed) => {
                            if (!confirmed) return;
                            if (assigned)
                              onRemove?.(selectedUserId, item.accessScopeId);
                            else onAssign?.(selectedUserId, item.accessScopeId);
                          });
                        }}
                      >
                        {assigned
                          ? ar
                            ? "إزالة النطاق المطابق"
                            : "Remove exact scope"
                          : ar
                            ? "تعيين النطاق المطابق"
                            : "Assign exact scope"}
                      </button>
                    ) : !assignable ? (
                      <p>
                        {ar
                          ? "يُشتق هذا النطاق من هوية المستخدم ولا يمكن تعيينه أو إزالته هنا."
                          : "This scope is identity-derived and cannot be assigned or removed here."}
                      </p>
                    ) : null}
                  </li>
                );
              })}
            </ul>
          ) : state.kind === "disabled" ? (
            <p>
              {ar
                ? "لا يتم تحميل نطاقات الصلاحيات حتى اكتمال عقد الجلسة وتفعيل الوحدة."
                : "Permission scopes are not loaded until the session contract and module activation are complete."}
            </p>
          ) : null}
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
          <p>
            {state.kind === "disabled"
              ? ar
                ? "موقوفة بأمان"
                : "Safely disabled"
              : ar
                ? "متصلة بالخادم"
                : "Backend connected"}
          </p>
          <p>
            {ar
              ? "الخادم هو المرجع النهائي للأذونات والنطاقات المطابقة."
              : "The backend is final authority for permissions and exact scopes."}
          </p>
        </aside>
      </div>

      {detail ? <ScopeDetail item={detail} locale={locale} /> : null}
      {access ? (
        <EffectiveAccessPreview
          access={access}
          catalogue={state.kind === "success" ? state.scopes : []}
          locale={locale}
        />
      ) : null}
    </section>
  );
}

function ScopeDetail({
  item,
  locale,
}: {
  readonly item: AccessScopeListItem;
  readonly locale: "ar" | "en";
}) {
  const ar = locale === "ar";
  const type = scopeTypeDetails(item.scopeType, locale);
  return (
    <aside>
      <h2>{ar ? "تفاصيل النطاق" : "Scope detail"}</h2>
      <p>
        <strong>{type.label}</strong> <bdi>({item.scopeType})</bdi>
      </p>
      <p>{type.description}</p>
      <dl>
        <div>
          <dt>{type.targetLabel}</dt>
          <dd>
            <bdi>{item.targetId}</bdi>
          </dd>
        </div>
        <div>
          <dt>{ar ? "معرّف نطاق الوصول" : "Access-scope identifier"}</dt>
          <dd>
            <bdi>{item.accessScopeId}</bdi>
          </dd>
        </div>
      </dl>
    </aside>
  );
}

function EffectiveAccessPreview({
  access,
  catalogue,
  locale,
}: {
  readonly access: EffectiveAccess;
  readonly catalogue: readonly AccessScopeListItem[];
  readonly locale: "ar" | "en";
}) {
  const ar = locale === "ar";
  return (
    <aside
      aria-labelledby="effective-access-title"
      className="scopes-effective-access"
    >
      <h2 id="effective-access-title">
        {ar ? "الوصول الفعلي المطابق" : "Exact effective access"}
      </h2>
      <p>
        {ar
          ? "تعرض المعاينة ما أعاده الخادم فقط. لا تُوسّع أي علاقة أصل/تابع هذه القائمة."
          : "This preview shows only the server projection. No parent/descendant relationship expands this list."}
      </p>
      <h3>{ar ? "النطاقات" : "Scopes"}</h3>
      {access.resolvedScopes.length === 0 ? (
        <p>{ar ? "لا توجد نطاقات فعلية." : "No effective scopes."}</p>
      ) : (
        <ul>
          {access.resolvedScopes.map((resolved) => {
            const type = scopeTypeDetails(resolved.type, locale);
            const item = catalogue.find(
              (candidate) =>
                candidate.scopeType === resolved.type &&
                candidate.targetId === resolved.resourceId,
            );
            return (
              <li key={`${resolved.type}:${resolved.resourceId}`}>
                <strong>{type.label}</strong> <bdi>({resolved.type})</bdi> —{" "}
                {item
                  ? ar
                    ? (item.name.ar ?? item.name.en)
                    : item.name.en
                  : null}{" "}
                <bdi>{resolved.resourceId}</bdi>
              </li>
            );
          })}
        </ul>
      )}
      <h3>{ar ? "الأذونات الفعلية" : "Effective permissions"}</h3>
      <ul>
        {access.effectivePermissions.map((permission) => (
          <li key={permission}>
            <bdi>{permission}</bdi>
          </li>
        ))}
      </ul>
    </aside>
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
