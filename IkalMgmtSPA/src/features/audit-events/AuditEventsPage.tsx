import { useState } from "react";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import type {
  AuditEventDetailViewModel,
  AuditEventViewModel,
  AuditEventsState,
  AuditViewerSearchInput,
} from "./model";
import { SafeStructuredViewer } from "./SafeStructuredViewer";
import { useFocusLayer } from "@shared/ui/use-focus-layer";

export function AuditEventsPage({
  locale,
  scope,
  state = { kind: "disabled" },
  detail = null,
  onCloseDetail,
  onSearch,
  onSupportReference,
  onSelect,
  onExport,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: AuditEventsState;
  readonly detail?: AuditEventDetailViewModel | null;
  readonly onCloseDetail?: () => void;
  readonly onSearch?: (filters: AuditViewerSearchInput) => void;
  readonly onSupportReference?: (requestId: string) => void;
  readonly onSelect?: (eventId: string) => void;
  readonly onExport?: () => void;
}) {
  const ar = locale === "ar";
  const [filters, setFilters] = useState<AuditViewerSearchInput>(emptyFilters);
  const [filtersExpanded, setFiltersExpanded] = useState(true);
  const events = state.kind === "success" ? state.events : [];
  const actionOptions = uniqueOptions(
    events.map((event) => event.action),
    filters.action,
  );
  const resourceTypeOptions = uniqueOptions(
    events.map((event) => event.resourceType),
    filters.resourceType,
  );
  const actorOptions = uniqueEntityOptions(
    events,
    (event) => event.actorUserId,
    (event) => auditActorLabel(event, ar),
  );
  const resourceOptions = uniqueEntityOptions(
    events,
    (event) => event.resourceId,
    (event) => auditResourceLabel(event, ar),
  );
  const activeFilterCount = [
    filters.actorUserId,
    filters.action,
    filters.resourceType,
    filters.resourceId,
    filters.requestId,
    filters.correlationId,
    filters.createdFrom,
    filters.createdTo,
  ].filter((value) => value.trim() !== "").length;
  const updateFilter = (field: keyof AuditViewerSearchInput, value: string) => {
    setFilters((current) => ({ ...current, [field]: value }));
  };
  return (
    <section aria-labelledby="audit-events-title" className="audit-events-page">
      <PageMeta
        breadcrumbs={
          ar ? ["الرئيسية", "التدقيق", "الأحداث"] : ["Home", "Audit", "Events"]
        }
        title={ar ? "سجل التدقيق" : "Audit Events"}
      />
      <header className="audit-events-page__header">
        <div>
          <span>{ar ? "الأمان والامتثال" : "Security and compliance"}</span>
          <h1 id="audit-events-title">{ar ? "سجل التدقيق" : "Audit Events"}</h1>
          <p>
            {ar
              ? "راجع الأنشطة الحساسة ضمن نطاقك الحالي وتتبّع مراجع الطلبات بأمان."
              : "Review sensitive activity in the current scope and trace request references safely."}
          </p>
        </div>
        {onExport ? (
          <button
            className="audit-events-export"
            onClick={onExport}
            type="button"
          >
            {ar ? "تصدير النتائج" : "Export results"}
          </button>
        ) : null}
      </header>

      <section
        className="audit-filter-card"
        aria-labelledby="audit-filter-title"
      >
        <header className="audit-filter-card__header">
          <div className="audit-filter-card__heading">
            <span aria-hidden="true" className="audit-filter-card__icon">
              ⌕
            </span>
            <div>
              <span>{ar ? "بحث دقيق" : "Focused search"}</span>
              <h2 id="audit-filter-title">
                {ar ? "تصفية أحداث التدقيق" : "Filter audit events"}
              </h2>
              <p>
                {ar ? "النطاق الحالي" : "Current scope"}:{" "}
                {scope.company?.label ?? "—"}
                {scope.legalEntity ? ` · ${scope.legalEntity.label}` : ""}
                {scope.brand ? ` · ${scope.brand.label}` : ""}
              </p>
            </div>
          </div>
          <div className="audit-filter-card__controls">
            {activeFilterCount > 0 ? (
              <span className="audit-filter-card__count">
                {activeFilterCount} {ar ? "نشطة" : "active"}
              </span>
            ) : null}
            <button
              aria-controls="audit-filter-fields"
              aria-expanded={filtersExpanded}
              className="audit-filter-card__toggle"
              onClick={() => {
                setFiltersExpanded((expanded) => !expanded);
              }}
              type="button"
            >
              <span>
                {filtersExpanded
                  ? ar
                    ? "إخفاء الفلاتر"
                    : "Hide filters"
                  : ar
                    ? "إظهار الفلاتر"
                    : "Show filters"}
              </span>
              <span
                aria-hidden="true"
                className="audit-filter-card__chevron"
                data-expanded={filtersExpanded}
              >
                <svg focusable="false" viewBox="0 0 24 24">
                  <path d="m7 9.5 5 5 5-5" />
                </svg>
              </span>
            </button>
          </div>
        </header>

        {filtersExpanded ? (
          <form
            className="audit-events-filters"
            id="audit-filter-fields"
            onSubmit={(event) => {
              event.preventDefault();
              onSearch?.(filters);
            }}
          >
            <div className="audit-events-filters__grid">
              <select
                aria-label={ar ? "المنفذ" : "Actor"}
                onChange={(event) => {
                  updateFilter("actorUserId", event.target.value);
                }}
                value={filters.actorUserId}
              >
                <option value="">{ar ? "كل المنفذين" : "All actors"}</option>
                {actorOptions.map((option) => (
                  <option key={option.id} value={option.id}>
                    {option.label}
                  </option>
                ))}
              </select>
              <select
                aria-label={ar ? "الإجراء" : "Action"}
                onChange={(event) => {
                  updateFilter("action", event.target.value);
                }}
                value={filters.action}
              >
                <option value="">{ar ? "كل الإجراءات" : "All actions"}</option>
                {actionOptions.map((option) => (
                  <option key={option} value={option}>
                    {operationalValueLabel(option, ar)}
                  </option>
                ))}
              </select>
              <select
                aria-label={ar ? "نوع المورد" : "Resource type"}
                onChange={(event) => {
                  updateFilter("resourceType", event.target.value);
                }}
                value={filters.resourceType}
              >
                <option value="">
                  {ar ? "كل أنواع الموارد" : "All resource types"}
                </option>
                {resourceTypeOptions.map((option) => (
                  <option key={option} value={option}>
                    {operationalValueLabel(option, ar)}
                  </option>
                ))}
              </select>
              <select
                aria-label={ar ? "المورد" : "Resource"}
                onChange={(event) => {
                  updateFilter("resourceId", event.target.value);
                }}
                value={filters.resourceId}
              >
                <option value="">{ar ? "كل الموارد" : "All resources"}</option>
                {resourceOptions.map((option) => (
                  <option key={option.id} value={option.id}>
                    {option.label}
                  </option>
                ))}
              </select>
              <input
                aria-label={ar ? "من" : "From"}
                onChange={(event) => {
                  updateFilter("createdFrom", event.target.value);
                }}
                placeholder={ar ? "من التاريخ والوقت" : "From date and time"}
                type="datetime-local"
                value={filters.createdFrom}
              />
              <input
                aria-label={ar ? "إلى" : "To"}
                onChange={(event) => {
                  updateFilter("createdTo", event.target.value);
                }}
                placeholder={ar ? "إلى التاريخ والوقت" : "To date and time"}
                type="datetime-local"
                value={filters.createdTo}
              />
            </div>
            <footer className="audit-events-filters__actions">
              <button
                className="audit-filter-clear"
                disabled={activeFilterCount === 0}
                onClick={() => {
                  setFilters(emptyFilters);
                  onSearch?.(emptyFilters);
                }}
                type="button"
              >
                {ar ? "مسح الفلاتر" : "Clear filters"}
              </button>
              <button
                className="audit-filter-apply"
                disabled={!onSearch}
                type="submit"
              >
                {ar ? "تطبيق الفلاتر" : "Apply filters"}
              </button>
            </footer>
          </form>
        ) : null}
      </section>
      {state.kind === "success" ? (
        <section
          aria-labelledby="audit-events-list-title"
          className="audit-events-list-card"
        >
          <header className="audit-events-list-card__header">
            <div className="audit-events-list-card__title">
              <span aria-hidden="true" className="audit-events-list-card__icon">
                ◫
              </span>
              <div>
                <span>{ar ? "سجل غير قابل للتغيير" : "Immutable history"}</span>
                <h2 id="audit-events-list-title">
                  {ar ? "قائمة أحداث التدقيق" : "Audit events list"}
                </h2>
                <p>
                  {ar
                    ? "راجع كل حدث وسياقه ومراجع التتبع من قائمة موحدة."
                    : "Review each event, its context, and trace references in one unified list."}
                </p>
              </div>
            </div>
            <span className="audit-events-list-card__count">
              {String(state.events.length)} {ar ? "حدث" : "events"}
            </span>
          </header>
          <ul className="audit-events-list">
            {state.events.map((event) => (
              <AuditEventListItem
                event={event}
                key={event.id}
                locale={locale}
                {...(onSelect ? { onSelect } : {})}
              />
            ))}
          </ul>
        </section>
      ) : (
        <p
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          aria-live="polite"
          role={isError(state.kind) ? "alert" : "status"}
        >
          {stateMessage(state.kind, ar)}
        </p>
      )}
      {detail !== null ? (
        <AuditEventDetailDialog
          detail={detail}
          locale={locale}
          onClose={onCloseDetail}
          onSupportReference={onSupportReference}
        />
      ) : null}
    </section>
  );
}

const emptyFilters: AuditViewerSearchInput = Object.freeze({
  actorUserId: "",
  action: "",
  resourceType: "",
  resourceId: "",
  requestId: "",
  correlationId: "",
  createdFrom: "",
  createdTo: "",
});

function uniqueOptions(values: readonly (string | null)[], selected: string) {
  return [
    ...new Set(
      [...values, selected].filter(
        (value): value is string => value !== null && value.trim() !== "",
      ),
    ),
  ].sort((left, right) => left.localeCompare(right));
}

function AuditEventListItem({
  event,
  locale,
  onSelect,
}: {
  readonly event: AuditEventViewModel;
  readonly locale: "ar" | "en";
  readonly onSelect?: (id: string) => void;
}) {
  const ar = locale === "ar";
  const tone = auditActionTone(event.action);
  return (
    <li>
      <article className="audit-event-card" data-tone={tone}>
        <header className="audit-event-card__header">
          <span aria-hidden="true" className="audit-event-card__symbol">
            {auditActionSymbol(tone)}
          </span>
          <div>
            <span className="audit-event-card__resource-chip">
              {event.resourceType === null
                ? ar
                  ? "مورد عام"
                  : "General resource"
                : operationalValueLabel(event.resourceType, ar)}
            </span>
            <h3>{operationalValueLabel(event.action, ar)}</h3>
            <time dateTime={event.createdAt}>
              {formatRiyadhInstant(event.createdAt, locale)}
            </time>
          </div>
        </header>
        <dl className="audit-event-card__facts">
          <div>
            <dt>{ar ? "المورد" : "Resource"}</dt>
            <dd>{auditResourceLabel(event, ar)}</dd>
          </div>
          <div>
            <dt>{ar ? "المنفذ" : "Actor"}</dt>
            <dd>{auditActorLabel(event, ar)}</dd>
          </div>
          <div>
            <dt>{ar ? "تتبّع الطلب" : "Request trace"}</dt>
            <dd>{auditTraceLabel(event.requestId, ar)}</dd>
          </div>
        </dl>
        <footer className="audit-event-card__footer">
          <span>
            {event.hasDetails
              ? ar
                ? "يتضمن بيانات منظمة"
                : "Structured data available"
              : ar
                ? "لا توجد بيانات إضافية"
                : "No additional data"}
          </span>
          <button
            disabled={!onSelect}
            type="button"
            onClick={() => onSelect?.(event.id)}
          >
            {ar ? "عرض التفاصيل" : "View details"}
            <span aria-hidden="true">↗</span>
          </button>
        </footer>
      </article>
    </li>
  );
}

function AuditEventDetailDialog({
  detail,
  locale,
  onClose,
  onSupportReference,
}: {
  readonly detail: AuditEventDetailViewModel;
  readonly locale: "ar" | "en";
  readonly onClose: (() => void) | undefined;
  readonly onSupportReference: ((requestId: string) => void) | undefined;
}) {
  const ar = locale === "ar";
  const close = onClose ?? (() => undefined);
  const dialogRef = useFocusLayer<HTMLDivElement>(close);
  return (
    <div className="audit-event-detail-layer">
      <div
        aria-labelledby="audit-detail-title"
        aria-modal="true"
        className="audit-event-detail-dialog"
        ref={dialogRef}
        role="dialog"
        tabIndex={-1}
      >
        <header className="audit-event-detail-dialog__header">
          <span aria-hidden="true" className="audit-event-detail-dialog__icon">
            ◎
          </span>
          <div>
            <span>
              {ar ? "سجل تدقيق غير قابل للتغيير" : "Immutable audit record"}
            </span>
            <h2 id="audit-detail-title">
              {ar ? "تفاصيل حدث التدقيق" : "Audit event details"}
            </h2>
            <p>{operationalValueLabel(detail.action, ar)}</p>
          </div>
          <button
            aria-label={ar ? "إغلاق نافذة التفاصيل" : "Close details window"}
            className="audit-event-detail-dialog__close"
            disabled={!onClose}
            onClick={onClose}
            type="button"
          >
            ×
          </button>
        </header>
        <div className="audit-event-detail-dialog__body">
          <dl className="audit-event-detail-dialog__facts">
            <div>
              <dt>{ar ? "الوقت" : "Time"}</dt>
              <dd>{formatRiyadhInstant(detail.createdAt, locale)}</dd>
            </div>
            <div>
              <dt>{ar ? "المنفذ" : "Actor"}</dt>
              <dd>{auditActorLabel(detail, ar)}</dd>
            </div>
            <div>
              <dt>{ar ? "المورد" : "Resource"}</dt>
              <dd>{auditResourceLabel(detail, ar)}</dd>
            </div>
            <div>
              <dt>{ar ? "تتبّع الطلب" : "Request trace"}</dt>
              <dd>{auditTraceLabel(detail.requestId, ar)}</dd>
            </div>
            <div>
              <dt>{ar ? "سلسلة الطلبات" : "Request chain"}</dt>
              <dd>{auditTraceLabel(detail.correlationId, ar)}</dd>
            </div>
            <div>
              <dt>{ar ? "النطاق" : "Scope"}</dt>
              <dd>{auditScopeLabel(detail, ar)}</dd>
            </div>
          </dl>
          <section className="audit-event-detail-dialog__structured">
            <header>
              <h3>{ar ? "بيانات الحدث المنظمة" : "Structured event data"}</h3>
              <span>{ar ? "قراءة فقط" : "Read only"}</span>
            </header>
            <SafeStructuredViewer
              label={ar ? "بيانات الحدث المنظمة" : "Structured event data"}
              locale={locale}
              references={auditReferenceLabels(detail, ar)}
              value={detail.details}
            />
          </section>
        </div>
        <footer className="audit-event-detail-dialog__actions">
          {detail.requestId !== null && onSupportReference !== undefined ? (
            <button
              className="audit-event-detail-dialog__support"
              onClick={() => {
                if (detail.requestId !== null)
                  onSupportReference(detail.requestId);
              }}
              type="button"
            >
              {ar ? "إرسال المرجع للدعم" : "Send reference to support"}
            </button>
          ) : null}
          <button
            className="audit-event-detail-dialog__done"
            disabled={!onClose}
            onClick={onClose}
            type="button"
          >
            {ar ? "تم" : "Done"}
          </button>
        </footer>
      </div>
    </div>
  );
}

function auditActionTone(action: string): "neutral" | "positive" | "critical" {
  const normalized = action.toLowerCase();
  if (/delete|remove|disable|reject|revoke|fail/u.test(normalized))
    return "critical";
  if (/create|add|assign|activate|approve|publish/u.test(normalized))
    return "positive";
  return "neutral";
}

function auditActionSymbol(tone: "neutral" | "positive" | "critical") {
  if (tone === "positive") return "+";
  if (tone === "critical") return "!";
  return "↺";
}

function auditActorLabel(event: AuditEventViewModel, ar: boolean) {
  if (event.actorUserId === null) return ar ? "النظام" : "System";
  return (
    (ar ? event.actorDisplayNameAr : event.actorDisplayNameEn) ??
    event.actorDisplayNameEn ??
    event.actorDisplayNameAr ??
    (ar ? "مستخدم سابق" : "Former user")
  );
}

function auditResourceLabel(event: AuditEventViewModel, ar: boolean) {
  const type =
    event.resourceType === null
      ? ar
        ? "سجل عام"
        : "General record"
      : operationalValueLabel(event.resourceType, ar);
  const name =
    (ar ? event.resourceDisplayNameAr : event.resourceDisplayNameEn) ??
    event.resourceDisplayNameEn ??
    event.resourceDisplayNameAr;
  return name === null ? type : `${type} · ${name}`;
}

function auditTraceLabel(value: string | null, ar: boolean) {
  return value === null
    ? ar
      ? "غير مسجل"
      : "Not recorded"
    : ar
      ? "متاح لفريق الدعم"
      : "Available to support";
}

function auditScopeLabel(event: AuditEventViewModel, ar: boolean) {
  const labels = [
    (ar ? event.companyDisplayNameAr : event.companyDisplayNameEn) ??
      event.companyDisplayNameEn ??
      event.companyDisplayNameAr,
    (ar ? event.legalEntityDisplayNameAr : event.legalEntityDisplayNameEn) ??
      event.legalEntityDisplayNameEn ??
      event.legalEntityDisplayNameAr,
    (ar ? event.brandDisplayNameAr : event.brandDisplayNameEn) ??
      event.brandDisplayNameEn ??
      event.brandDisplayNameAr,
  ].filter((value): value is string => value !== null);
  return labels.length === 0
    ? ar
      ? "نطاق الشركة"
      : "Company scope"
    : labels.join(" · ");
}

function auditReferenceLabels(event: AuditEventViewModel, ar: boolean) {
  return Object.fromEntries(
    [
      [event.actorUserId, auditActorLabel(event, ar)],
      [event.companyId, auditScopeLabel(event, ar)],
      [event.legalEntityId, auditScopeLabel(event, ar)],
      [event.brandId, auditScopeLabel(event, ar)],
      [event.resourceId, auditResourceLabel(event, ar)],
      [event.requestId, ar ? "مرجع طلب الدعم" : "Support request reference"],
    ].filter((entry): entry is [string, string] => entry[0] !== null),
  );
}

function uniqueEntityOptions(
  events: readonly AuditEventViewModel[],
  idOf: (event: AuditEventViewModel) => string | null,
  labelOf: (event: AuditEventViewModel) => string,
) {
  const labels = new Map<string, string>();
  for (const event of events) {
    const id = idOf(event);
    if (id !== null) labels.set(id, labelOf(event));
  }
  return [...labels].map(([id, label]) => ({ id, label }));
}

function stateMessage(
  kind: Exclude<AuditEventsState["kind"], "success">,
  ar: boolean,
) {
  const messages = {
    loading: ["جارٍ تحميل أحداث التدقيق", "Loading audit events"],
    empty: ["لا توجد أحداث تدقيق", "No audit events"],
    "filtered-empty": ["لا توجد نتائج مطابقة", "No matching audit events"],
    "permission-limited": ["الوصول غير متاح", "Access is unavailable"],
    "not-found": ["الصفحة غير متاحة", "Page unavailable"],
    validation: ["تعذر التحقق من البحث", "The search could not be validated"],
    conflict: ["تغيرت البيانات على الخادم", "The server data has changed"],
    "stale-version": ["البيانات المعروضة قديمة", "The displayed data is stale"],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": ["الخدمة غير متاحة", "The service is unavailable"],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["الوحدة غير مفعّلة", "The module is disabled"],
    submitting: ["جارٍ إرسال البحث", "Submitting search"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function isError(kind: Exclude<AuditEventsState["kind"], "success">) {
  return [
    "not-found",
    "validation",
    "conflict",
    "stale-version",
    "rate-limited",
    "integration-error",
    "offline",
  ].includes(kind);
}

export default AuditEventsPage;
