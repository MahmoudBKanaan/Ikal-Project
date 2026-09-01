import type { EffectiveAccess } from "@features/users/api";
import type { UserDirectoryRow } from "@features/users/model";
import type { CurrentScope } from "@shared/scope/current-scope";
import { Scope } from "@shared/scope/scope-catalogue";
import { requestConfirmation } from "@shared/ui/confirmation-flow";
import { PageMeta } from "@shared/ui/PageMeta";
import { useFocusLayer } from "@shared/ui/use-focus-layer";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import { useEffect, useId, useState } from "react";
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
  privilegedAdministrator = false,
  users = [],
  selectedUserId = null,
  access = null,
  detail = null,
  detailStatus = detail === null ? "idle" : "success",
  onAssign,
  onRemove,
  onPreview,
  onSelect,
  onCloseDetail,
  onRetryDetail,
  onUserChange,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: ScopesState;
  readonly mayManage?: boolean;
  readonly mayReadUsers?: boolean;
  readonly privilegedAdministrator?: boolean;
  readonly users?: readonly UserDirectoryRow[];
  readonly selectedUserId?: string | null;
  readonly access?: EffectiveAccess | null;
  readonly detail?: AccessScopeListItem | null;
  readonly detailStatus?: "idle" | "loading" | "success" | "error";
  readonly onAssign?: (u: string, s: string) => Promise<void>;
  readonly onRemove?: (u: string, s: string) => Promise<void>;
  readonly onPreview?: (u: string) => void;
  readonly onSelect?: (id: string) => void;
  readonly onCloseDetail?: () => void;
  readonly onRetryDetail?: () => void;
  readonly onUserChange?: (id: string | null) => void;
}) {
  const ar = locale === "ar";
  const [referenceExpanded, setReferenceExpanded] = useState(false);
  const typeReference = supportedScopeTypeDetails(locale);
  const selectedUser = users.find((user) => user.id === selectedUserId);
  void scope;
  return (
    <section aria-labelledby="scopes-title" className="scopes-page">
      <PageMeta
        breadcrumbs={
          ar ? ["الرئيسية", "نطاقات الصلاحيات"] : ["Home", "Permission scopes"]
        }
        title={ar ? "نطاقات الصلاحيات" : "Permission scopes"}
      />
      <header className="scopes-hero">
        <span aria-hidden="true" className="scopes-hero__icon">
          <svg focusable="false" viewBox="0 0 24 24">
            <path d="M12 3 5 6v5c0 4.4 2.9 7.8 7 9.2 4.1-1.4 7-4.8 7-9.2V6l-7-3Z" />
            <circle cx="12" cy="10" r="2.2" />
            <path d="M8.5 16c.8-1.5 2-2.2 3.5-2.2s2.7.7 3.5 2.2" />
          </svg>
        </span>
        <div className="scopes-hero__copy">
          <span>
            {ar ? "الأمان والتحكم بالوصول" : "Security and access control"}
          </span>
          <div className="scopes-hero__title-row">
            <h1 id="scopes-title">
              {ar ? "نطاقات الصلاحيات" : "Permission scopes"}
            </h1>
            <button
              aria-controls="scope-type-reference"
              aria-expanded={referenceExpanded}
              className="scopes-reference-toggle"
              onClick={() => {
                setReferenceExpanded((expanded) => !expanded);
              }}
              type="button"
            >
              <span>{ar ? "مرجع النطاقات" : "Scope reference"}</span>
              <span
                aria-hidden="true"
                className="scopes-reference-toggle__icon"
              >
                {referenceExpanded ? "−" : "+"}
              </span>
            </button>
          </div>
          <p className="scopes-exact-note">
            {ar
              ? "كل نطاق مطابق لنوع ومعرّف واحد. نطاق الشركة أو الكيان القانوني أو العلامة لا يمنح تلقائياً نطاقات الجهات التابعة."
              : "Every grant matches one exact type and identifier. Company, legal-entity, and brand scopes never automatically grant descendant scopes."}
          </p>
        </div>
      </header>

      <section
        aria-labelledby="scope-types-title"
        className="scopes-type-reference"
        hidden={!referenceExpanded}
        id="scope-type-reference"
      >
        <header className="scopes-section-heading">
          <div>
            <span>{ar ? "مرجع النطاقات" : "Scope reference"}</span>
            <h2 id="scope-types-title">
              {ar ? "أنواع النطاقات الثمانية" : "Eight supported scope types"}
            </h2>
          </div>
          <strong>{typeReference.length}</strong>
        </header>
        <ul>
          {typeReference.map((type) => (
            <li key={type.type}>
              <strong>{type.label}</strong>{" "}
              {!ar ? <bdi>({type.type})</bdi> : null}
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
        <div className="scopes-user-picker__heading">
          <span aria-hidden="true">
            <svg focusable="false" viewBox="0 0 24 24">
              <circle cx="12" cy="8" r="3.25" />
              <path d="M5.75 19c.8-3.4 2.9-5.1 6.25-5.1s5.45 1.7 6.25 5.1" />
            </svg>
          </span>
          <div>
            <h2 id="scope-user-title">
              {ar ? "مستخدم المعاينة والتعيين" : "Preview and assignment user"}
            </h2>
            <p>
              {ar
                ? "اختر مستخدماً لمراجعة وصوله الفعلي وإدارة نطاقاته المطابقة."
                : "Select a user to review effective access and manage exact scopes."}
            </p>
          </div>
        </div>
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
                  {user.displayName} ·{" "}
                  {operationalValueLabel(user.userType, ar)} ·{" "}
                  {operationalValueLabel(user.status, ar)}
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

      {access ? (
        <EffectiveAccessPreview
          access={access}
          catalogue={state.kind === "success" ? state.scopes : []}
          locale={locale}
        />
      ) : null}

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
                const assignable = isExplicitlyAssignableScope(
                  item.scopeType,
                  selectedUser,
                  privilegedAdministrator,
                );
                return (
                  <li data-assigned={assigned} key={item.accessScopeId}>
                    <strong>{scopeDisplayName(item, locale)}</strong>
                    <p>
                      {type.label} {!ar ? <bdi>({item.scopeType})</bdi> : null}
                    </p>
                    <p>{type.description}</p>
                    <dl>
                      <div>
                        <dt>{type.targetLabel}</dt>
                        <dd>{scopeDisplayName(item, locale)}</dd>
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
                        aria-controls="scope-detail-dialog"
                        aria-expanded={
                          detail?.accessScopeId === item.accessScopeId
                        }
                        aria-haspopup="dialog"
                        className="scopes-detail-action"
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
                        className="scopes-assignment-action"
                        data-assigned={assigned}
                        type="button"
                        onClick={() => {
                          void requestConfirmation({
                            title: ar
                              ? assigned
                                ? "إزالة النطاق المطابق"
                                : "تعيين النطاق المطابق"
                              : assigned
                                ? "Remove exact scope"
                                : "Assign exact scope",
                            consequence: ar
                              ? assigned
                                ? "إزالة هذا النطاق المطابق؟ سيتم تسجيل العملية."
                                : "تعيين هذا النطاق المطابق؟ سيتم تسجيل العملية."
                              : assigned
                                ? "Remove this exact scope? The action will be audited."
                                : "Assign this exact scope? The action will be audited.",
                            tone: "security",
                            confirmLabel: ar
                              ? assigned
                                ? "إزالة النطاق"
                                : "تعيين النطاق"
                              : assigned
                                ? "Remove scope"
                                : "Assign scope",
                            submittingLabel: ar
                              ? "جارٍ حفظ النطاق…"
                              : "Saving scope…",
                            failureMessage: ar
                              ? "تعذر إكمال تغيير النطاق. راجع أحدث صلاحيات المستخدم وحاول مرة أخرى."
                              : "The scope change could not be completed. Review the user's latest access and try again.",
                            execute: async () => {
                              if (assigned) {
                                await onRemove?.(
                                  selectedUserId,
                                  item.accessScopeId,
                                );
                              } else {
                                await onAssign?.(
                                  selectedUserId,
                                  item.accessScopeId,
                                );
                              }
                            },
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
                          ? item.scopeType === Scope.Self
                            ? "يُشتق نطاق الذات من هوية المستخدم ولا يمكن تعيينه أو إزالته."
                            : "هذا النطاق غير متوافق مع نوع المستخدم أو أدواره، أو يتطلب مسؤولاً ذا امتيازات."
                          : item.scopeType === Scope.Self
                            ? "SELF is identity-derived and cannot be assigned or removed."
                            : "This scope is incompatible with the user's type or roles, or requires a privileged administrator."}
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
      </div>

      {detail ? (
        <ScopeDetailDialog
          item={detail}
          locale={locale}
          onClose={onCloseDetail ?? (() => undefined)}
          status={detailStatus}
          {...(onRetryDetail === undefined ? {} : { onRetry: onRetryDetail })}
        />
      ) : null}
    </section>
  );
}

function ScopeDetailDialog({
  item,
  locale,
  status,
  onClose,
  onRetry,
}: {
  readonly item: AccessScopeListItem;
  readonly locale: "ar" | "en";
  readonly status: "idle" | "loading" | "success" | "error";
  readonly onClose: () => void;
  readonly onRetry?: () => void;
}) {
  const ar = locale === "ar";
  const type = scopeTypeDetails(item.scopeType, locale);
  const titleId = useId();
  const dialogRef = useFocusLayer<HTMLDialogElement>(onClose);
  useEffect(() => {
    const dialog = dialogRef.current;
    if (dialog === null) return;
    if (typeof dialog.showModal === "function") dialog.showModal();
    else dialog.setAttribute("open", "");
    dialog.querySelector<HTMLElement>(".scopes-detail-dialog__close")?.focus();
    return () => {
      if (typeof dialog.close === "function" && dialog.open) dialog.close();
      else dialog.removeAttribute("open");
    };
  }, [dialogRef]);
  return (
    <dialog
      aria-busy={status === "loading"}
      aria-labelledby={titleId}
      aria-modal="true"
      className="scopes-detail-dialog"
      id="scope-detail-dialog"
      onCancel={(event) => {
        event.preventDefault();
        onClose();
      }}
      ref={dialogRef}
    >
      <article className="scopes-detail-dialog__surface">
        <header className="scopes-detail-dialog__header">
          <span aria-hidden="true" className="scopes-detail-dialog__icon">
            <svg focusable="false" viewBox="0 0 24 24">
              <path d="M12 3 5 6v5c0 4.4 2.9 7.8 7 9.2 4.1-1.4 7-4.8 7-9.2V6l-7-3Z" />
              <path d="M9.5 11.5 11 13l3.5-4" />
            </svg>
          </span>
          <div>
            <span>
              {ar ? "دليل نطاقات الصلاحيات" : "Permission-scope catalogue"}
            </span>
            <h2 id={titleId}>{ar ? "تفاصيل النطاق" : "Scope detail"}</h2>
          </div>
          <button
            aria-label={ar ? "إغلاق تفاصيل النطاق" : "Close scope detail"}
            className="scopes-detail-dialog__close"
            onClick={onClose}
            type="button"
          >
            <span aria-hidden="true">×</span>
          </button>
        </header>

        {status === "loading" ? (
          <div className="scopes-detail-dialog__status" role="status">
            <span
              aria-hidden="true"
              className="scopes-detail-dialog__spinner"
            />
            {ar
              ? "جارٍ تحميل أحدث تفاصيل النطاق"
              : "Loading the latest scope details"}
          </div>
        ) : null}
        {status === "error" ? (
          <div className="scopes-detail-dialog__error" role="alert">
            <div>
              <strong>
                {ar ? "تعذر تحديث التفاصيل" : "Details could not be refreshed"}
              </strong>
              <p>
                {ar
                  ? "يتم عرض بيانات الدليل الحالية. أعد المحاولة لجلب أحدث نسخة من الخادم."
                  : "The current catalogue data is shown. Retry to fetch the latest server version."}
              </p>
            </div>
            {onRetry ? (
              <button onClick={onRetry} type="button">
                {ar ? "إعادة المحاولة" : "Retry"}
              </button>
            ) : null}
          </div>
        ) : null}

        <section className="scopes-detail-dialog__body">
          <div className="scopes-detail-dialog__summary">
            <span>{scopeDisplayName(item, locale)}</span>
            <strong>{type.label}</strong>
            <bdi>{operationalValueLabel(item.scopeType, ar)}</bdi>
          </div>
          <p>{type.description}</p>
          <dl>
            <div>
              <dt>{type.targetLabel}</dt>
              <dd>{scopeDisplayName(item, locale)}</dd>
            </div>
            <div>
              <dt>{ar ? "معرّف المورد" : "Resource identifier"}</dt>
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
            <div>
              <dt>{ar ? "معرّف الشركة" : "Company identifier"}</dt>
              <dd>
                <bdi>{item.companyId}</bdi>
              </dd>
            </div>
            <div>
              <dt>{ar ? "طريقة التعيين" : "Assignment mode"}</dt>
              <dd>
                {type.assignmentMode === "IDENTITY_DERIVED"
                  ? ar
                    ? "مشتق من الهوية"
                    : "Identity-derived"
                  : ar
                    ? "تعيين صريح قابل للإزالة"
                    : "Explicit removable assignment"}
              </dd>
            </div>
          </dl>
          <p className="scopes-detail-dialog__note">
            {ar
              ? "ينطبق هذا النطاق على نوع المورد ومعرّفه المطابقين فقط، ولا يمنح وصولاً ضمنياً إلى الموارد التابعة."
              : "This scope applies only to the exact resource type and identifier; it does not imply access to descendants."}
          </p>
        </section>

        <footer className="scopes-detail-dialog__footer">
          <button onClick={onClose} type="button">
            {ar ? "تم" : "Done"}
          </button>
        </footer>
      </article>
    </dialog>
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
                <strong>{type.label}</strong>{" "}
                {!ar ? <bdi>({resolved.type})</bdi> : null} —{" "}
                {item
                  ? scopeDisplayName(item, locale)
                  : ar
                    ? "الاسم غير متاح"
                    : "Name unavailable"}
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

function scopeDisplayName(
  item: AccessScopeListItem,
  locale: "ar" | "en",
): string {
  return locale === "ar" ? (item.name.ar ?? item.name.en) : item.name.en;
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
