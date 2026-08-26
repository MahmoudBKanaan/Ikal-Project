import { useState } from "react";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import type {
  AuditEventDetailViewModel,
  AuditEventViewModel,
  AuditEventsState,
  AuditViewerSearchInput,
} from "./model";
import { SafeStructuredViewer } from "./SafeStructuredViewer";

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
  const [filters, setFilters] = useState<AuditViewerSearchInput>({
    actorUserId: "",
    action: "",
    resourceType: "",
    resourceId: "",
    requestId: "",
    correlationId: "",
    createdFrom: "",
    createdTo: "",
  });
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
      <h1 id="audit-events-title">{ar ? "سجل التدقيق" : "Audit Events"}</h1>
      {onExport ? (
        <button onClick={onExport} type="button">
          {ar ? "تصدير" : "Export"}
        </button>
      ) : null}
      <form
        className="audit-events-filters"
        onSubmit={(event) => {
          event.preventDefault();
          onSearch?.(filters);
        }}
      >
        <p>
          {ar ? "النطاق الحالي" : "Current scope"}: {scope.company?.label ?? "—"}
          {scope.legalEntity ? ` · ${scope.legalEntity.label}` : ""}
          {scope.brand ? ` · ${scope.brand.label}` : ""}
        </p>
        <label>
          {ar ? "معرّف المنفذ" : "Actor ID"}
          <input
            dir="ltr"
            onChange={(event) => updateFilter("actorUserId", event.target.value)}
            value={filters.actorUserId}
          />
        </label>
        <label>
          {ar ? "الإجراء" : "Action"}
          <input
            onChange={(event) => {
              updateFilter("action", event.target.value);
            }}
            value={filters.action}
          />
        </label>
        <label>
          {ar ? "نوع المورد" : "Resource type"}
          <input
            onChange={(event) => {
              updateFilter("resourceType", event.target.value);
            }}
            value={filters.resourceType}
          />
        </label>
        <label>
          {ar ? "معرّف المورد" : "Resource ID"}
          <input
            dir="ltr"
            onChange={(event) => updateFilter("resourceId", event.target.value)}
            value={filters.resourceId}
          />
        </label>
        <label>
          {ar ? "معرّف الطلب" : "Request ID"}
          <input
            dir="ltr"
            onChange={(event) => {
              updateFilter("requestId", event.target.value);
            }}
            value={filters.requestId}
          />
        </label>
        <label>
          {ar ? "معرّف الارتباط" : "Correlation ID"}
          <input
            dir="ltr"
            onChange={(event) => updateFilter("correlationId", event.target.value)}
            value={filters.correlationId}
          />
        </label>
        <label>
          {ar ? "من" : "From"}
          <input
            onChange={(event) => {
              updateFilter("createdFrom", event.target.value);
            }}
            type="datetime-local"
            value={filters.createdFrom}
          />
        </label>
        <label>
          {ar ? "إلى" : "To"}
          <input
            onChange={(event) => {
              updateFilter("createdTo", event.target.value);
            }}
            type="datetime-local"
            value={filters.createdTo}
          />
        </label>
        <button disabled={!onSearch} type="submit">
          {ar ? "بحث" : "Search"}
        </button>
      </form>
      {state.kind === "success" ? (
        <>
          <div className="audit-events-table-region">
            <table>
              <caption className="sr-only">
                {ar ? "قائمة أحداث التدقيق" : "Audit event list"}
              </caption>
              <thead>
                <tr>
                  <th>{ar ? "الوقت" : "Time"}</th>
                  <th>{ar ? "الإجراء" : "Action"}</th>
                  <th>{ar ? "المورد" : "Resource"}</th>
                  <th>{ar ? "المنفذ" : "Actor"}</th>
                  <th>{ar ? "معرّف الطلب" : "Request ID"}</th>
                </tr>
              </thead>
              <tbody>
                {state.events.map((event) => (
                  <AuditEventRow
                    event={event}
                    key={event.id}
                    locale={locale}
                    {...(onSelect ? { onSelect } : {})}
                  />
                ))}
              </tbody>
            </table>
          </div>
          <div className="audit-events-cards">
            {state.events.map((event) => (
              <AuditEventCard
                event={event}
                key={event.id}
                locale={locale}
                {...(onSelect ? { onSelect } : {})}
              />
            ))}
          </div>
        </>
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
        <aside
          aria-labelledby="audit-detail-title"
          className="audit-event-detail-sheet"
        >
          <h2 id="audit-detail-title">
            {ar ? "تفاصيل حدث التدقيق" : "Audit event details"}
          </h2>
          <dl>
            <dt>{ar ? "الوقت" : "Time"}</dt>
            <dd>{formatRiyadhInstant(detail.createdAt, locale)}</dd>
            <dt>{ar ? "الإجراء" : "Action"}</dt>
            <dd>{detail.action}</dd>
            <dt>{ar ? "النطاق" : "Scope"}</dt>
            <dd>
              <bdi>{detail.companyId}</bdi> ·{" "}
              <bdi>{detail.legalEntityId ?? "—"}</bdi> ·{" "}
              <bdi>{detail.brandId ?? "—"}</bdi>
            </dd>
            <dt>{ar ? "مؤشر المخاطر" : "Risk marker"}</dt>
            <dd>{ar ? "غير متوفر في العقد" : "Not provided by contract"}</dd>
            <dt>{ar ? "معرّف الطلب" : "Request ID"}</dt>
            <dd>
              <bdi>{detail.requestId ?? "—"}</bdi>
            </dd>
            <dt>{ar ? "معرّف الارتباط" : "Correlation ID"}</dt>
            <dd><bdi>{detail.correlationId ?? "—"}</bdi></dd>
          </dl>
          {detail.requestId !== null && onSupportReference !== undefined ? (
            <button
              onClick={() => {
                if (detail.requestId !== null)
                  onSupportReference(detail.requestId);
              }}
              type="button"
            >
              {ar ? "إرسال المرجع للدعم" : "Send reference to support"}
            </button>
          ) : null}
          <SafeStructuredViewer
            label={ar ? "بيانات الحدث المنظمة" : "Structured event data"}
            value={detail.details}
          />
          <button
            disabled={!onCloseDetail}
            onClick={onCloseDetail}
            type="button"
          >
            {ar ? "إغلاق" : "Close"}
          </button>
        </aside>
      ) : null}
    </section>
  );
}

function AuditEventRow({
  event,
  locale,
  onSelect,
}: {
  readonly event: AuditEventViewModel;
  readonly locale: "ar" | "en";
  readonly onSelect?: (id: string) => void;
}) {
  return (
    <tr>
      <td>{formatRiyadhInstant(event.createdAt, locale)}</td>
      <td>{event.action}</td>
      <td>
        {event.resourceType ?? "—"} · <bdi>{event.resourceId ?? "—"}</bdi>
      </td>
      <td>
        <bdi>{event.actorUserId ?? (locale === "ar" ? "النظام" : "System")}</bdi>
      </td>
      <td>
        <bdi>{event.requestId ?? "—"}</bdi>
      </td>
      <td>
        <button type="button" onClick={() => onSelect?.(event.id)}>
          {locale === "ar" ? "التفاصيل" : "Details"}
        </button>
      </td>
    </tr>
  );
}

function AuditEventCard({
  event,
  locale,
  onSelect,
}: {
  readonly event: AuditEventViewModel;
  readonly locale: "ar" | "en";
  readonly onSelect?: (id: string) => void;
}) {
  const ar = locale === "ar";
  return (
    <article>
      <h2>{event.action}</h2>
      <p>{formatRiyadhInstant(event.createdAt, locale)}</p>
      <dl>
        <dt>{ar ? "المورد" : "Resource"}</dt>
        <dd>
          {event.resourceType ?? "—"} · <bdi>{event.resourceId ?? "—"}</bdi>
        </dd>
        <dt>{ar ? "المنفذ" : "Actor"}</dt>
        <dd>
          <bdi>{event.actorUserId ?? (ar ? "النظام" : "System")}</bdi>
        </dd>
        <dt>{ar ? "معرّف الطلب" : "Request ID"}</dt>
        <dd>
          <bdi>{event.requestId ?? "—"}</bdi>
        </dd>
      </dl>
      <button type="button" onClick={() => onSelect?.(event.id)}>
        {ar ? "التفاصيل" : "Details"}
      </button>
    </article>
  );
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
