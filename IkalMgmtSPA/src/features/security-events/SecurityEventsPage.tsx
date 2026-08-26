import { useState } from "react";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { useFocusLayer } from "@shared/ui/use-focus-layer";
import type { SecurityEventsState, SecurityEventViewModel } from "./model";

export function SecurityEventsPage({
  locale,
  scope,
  state = { kind: "disabled" },
  mayResolve = false,
  onResolve,
  detail = null,
  selectedRisk = null,
  onRiskChange,
  selectedEventType = null,
  selectedStatus = null,
  onEventTypeChange,
  onStatusChange,
  onCloseDetail,
  onSelect,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: SecurityEventsState;
  readonly mayResolve?: boolean;
  readonly onResolve?: (eventId: string, reason: string) => void;
  readonly detail?: SecurityEventViewModel | null;
  readonly selectedRisk?: string | null;
  readonly onRiskChange?: (risk: string | null) => void;
  readonly selectedEventType?: string | null;
  readonly selectedStatus?: string | null;
  readonly onEventTypeChange?: (eventType: string | null) => void;
  readonly onStatusChange?: (status: string | null) => void;
  readonly onCloseDetail?: () => void;
  readonly onSelect?: (event: SecurityEventViewModel) => void;
}) {
  const ar = locale === "ar";
  const [pendingResolutionId, setPendingResolutionId] = useState<string | null>(
    null,
  );
  const [resolutionReason, setResolutionReason] = useState("");
  const resolutionDialogRef = useFocusLayer<HTMLDialogElement>(() => {
    setPendingResolutionId(null);
    setResolutionReason("");
  });
  void scope;
  return (
    <section
      aria-labelledby="security-events-title"
      className="security-events-page"
    >
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "التدقيق", "أحداث الأمان"]
            : ["Home", "Audit", "Security events"]
        }
        title={ar ? "أحداث الأمان" : "Security Events"}
      />
      <h1 id="security-events-title">
        {ar ? "أحداث الأمان" : "Security Events"}
      </h1>
      <p>
        {ar
          ? "سجل أمني منفصل للحوادث والمخاطر، وليس سجل التدقيق التشغيلي."
          : "A separate security incident and risk ledger, not the operational audit log."}
      </p>
      <nav aria-label={ar ? "مستوى المخاطر" : "Risk level"}>
        {[
          [null, ar ? "الكل" : "All"],
          ["LOW", ar ? "منخفض" : "Low"],
          ["MEDIUM", ar ? "متوسط" : "Medium"],
          ["HIGH", ar ? "مرتفع" : "High"],
          ["CRITICAL", ar ? "حرج" : "Critical"],
        ].map(([risk, label]) => (
          <button
            aria-pressed={selectedRisk === risk}
            disabled={onRiskChange === undefined}
            key={risk ?? "all"}
            onClick={() => onRiskChange?.(risk ?? null)}
            type="button"
          >
            {label}
          </button>
        ))}
      </nav>
      <div className="security-event-filters">
        <label>
          {ar ? "نوع الحدث" : "Event type"}
          <input
            value={selectedEventType ?? ""}
            onChange={(event) =>
              onEventTypeChange?.(event.target.value.trim() || null)
            }
            placeholder={
              ar ? "مثال: API_RATE_LIMIT_ABUSE" : "e.g. API_RATE_LIMIT_ABUSE"
            }
          />
        </label>
        <label className="md-select-control">
          <span className="visually-hidden">{ar ? "الحالة" : "Status"}</span>
          <select
            aria-label={ar ? "الحالة" : "Status"}
            value={selectedStatus ?? ""}
            onChange={(event) => onStatusChange?.(event.target.value || null)}
          >
            <option value="">{ar ? "الحالة: الكل" : "Status: All"}</option>
            <option value="OPEN">OPEN</option>
            <option value="RESOLVED">RESOLVED</option>
          </select>
        </label>
      </div>
      {state.kind === "success" ? (
        <>
          <div className="security-events-table-region">
            <table>
              <caption className="sr-only">
                {ar ? "قائمة أحداث الأمان" : "Security event list"}
              </caption>
              <thead>
                <tr>
                  <th>{ar ? "الوقت" : "Time"}</th>
                  <th>{ar ? "النوع" : "Event type"}</th>
                  <th>{ar ? "المخاطر" : "Risk"}</th>
                  <th>{ar ? "الحالة" : "Status"}</th>
                  <th>{ar ? "المنفذ" : "Actor"}</th>
                  <th>{ar ? "الإجراء" : "Action"}</th>
                </tr>
              </thead>
              <tbody>
                {state.events.map((event) => (
                  <SecurityEventRow
                    event={event}
                    key={event.id}
                    locale={locale}
                    mayResolve={mayResolve}
                    onResolve={(id) => {
                      setPendingResolutionId(id);
                    }}
                    {...(onSelect ? { onSelect } : {})}
                  />
                ))}
              </tbody>
            </table>
          </div>
          <div className="security-events-cards">
            {state.events.map((event) => (
              <SecurityEventCard
                event={event}
                key={event.id}
                locale={locale}
                mayResolve={mayResolve}
                onResolve={(id) => {
                  setPendingResolutionId(id);
                }}
                {...(onSelect ? { onSelect } : {})}
              />
            ))}
          </div>
        </>
      ) : (
        <p
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          aria-live="polite"
          role={
            [
              "not-found",
              "validation",
              "conflict",
              "stale-version",
              "rate-limited",
              "integration-error",
              "offline",
            ].includes(state.kind)
              ? "alert"
              : "status"
          }
        >
          {stateMessage(state.kind, ar)}
        </p>
      )}
      {detail !== null ? (
        <aside
          aria-labelledby="security-event-detail-title"
          className="security-event-detail-sheet"
        >
          <h2 id="security-event-detail-title">
            {ar ? "تفاصيل حدث الأمان" : "Security event detail"}
          </h2>
          <dl>
            <dt>{ar ? "النوع" : "Event type"}</dt>
            <dd>{detail.eventType}</dd>
            <dt>{ar ? "الخطورة" : "Severity"}</dt>
            <dd>{detail.riskLevel}</dd>
            <dt>{ar ? "الوقت" : "Time"}</dt>
            <dd>{formatRiyadhInstant(detail.createdAt, locale)}</dd>
            <dt>{ar ? "المنفذ" : "Actor"}</dt>
            <dd>
              <bdi>{detail.actorUserId ?? "—"}</bdi>
            </dd>
            <dt>{ar ? "عنوان IP" : "IP address"}</dt>
            <dd>
              {ar ? "مقيّد وفق سياسة الخصوصية" : "Restricted by privacy policy"}
            </dd>
            <dt>{ar ? "معرّف الطلب" : "Request ID"}</dt>
            <dd>
              <bdi>{detail.requestId ?? "—"}</bdi>
            </dd>
            <dt>{ar ? "حالة المعالجة" : "Resolution status"}</dt>
            <dd>{detail.resolvedAt === null ? "OPEN" : "RESOLVED"}</dd>
            {detail.resolvedAt !== null ? (
              <>
                <dt>{ar ? "وقت المعالجة" : "Resolved at"}</dt>
                <dd>{formatRiyadhInstant(detail.resolvedAt, locale)}</dd>
                <dt>{ar ? "تمت المعالجة بواسطة" : "Resolved by"}</dt>
                <dd>
                  <bdi>{detail.resolvedBy ?? "—"}</bdi>
                </dd>
                <dt>{ar ? "سبب المعالجة" : "Resolution reason"}</dt>
                <dd>{detail.resolutionReason ?? "—"}</dd>
              </>
            ) : null}
          </dl>
          <button
            disabled={!onCloseDetail}
            onClick={onCloseDetail}
            type="button"
          >
            {ar ? "إغلاق" : "Close"}
          </button>
        </aside>
      ) : null}
      {pendingResolutionId !== null ? (
        <dialog
          aria-labelledby="security-resolution-title"
          aria-modal="true"
          open
          ref={resolutionDialogRef}
        >
          <h2 id="security-resolution-title">
            {ar ? "تأكيد المعالجة" : "Confirm resolution"}
          </h2>
          <p>
            {ar
              ? "سيُسجّل الخادم وقت المعالجة والمنفذ بشكل دائم."
              : "The server will permanently record the resolution time and resolver."}
          </p>
          <label>
            {ar ? "سبب المعالجة" : "Resolution reason"}
            <textarea
              required
              minLength={3}
              maxLength={500}
              value={resolutionReason}
              onChange={(event) => setResolutionReason(event.target.value)}
            />
          </label>
          <button
            disabled={
              onResolve === undefined || resolutionReason.trim().length < 3
            }
            onClick={() => {
              onResolve?.(pendingResolutionId, resolutionReason.trim());
              setPendingResolutionId(null);
              setResolutionReason("");
            }}
            type="button"
          >
            {ar ? "تأكيد" : "Confirm"}
          </button>
          <button
            onClick={() => {
              setPendingResolutionId(null);
              setResolutionReason("");
            }}
            type="button"
          >
            {ar ? "إلغاء" : "Cancel"}
          </button>
        </dialog>
      ) : null}
    </section>
  );
}

function SecurityEventRow(props: EventPresentationProps) {
  const { event, locale } = props;
  return (
    <tr>
      <td>{formatRiyadhInstant(event.createdAt, locale)}</td>
      <td>{event.eventType}</td>
      <td>{event.riskLevel}</td>
      <td>{event.resolvedAt === null ? "OPEN" : "RESOLVED"}</td>
      <td>
        <bdi>{event.actorUserId ?? "—"}</bdi>
      </td>
      <td>
        <button type="button" onClick={() => props.onSelect?.(event)}>
          {locale === "ar" ? "التفاصيل" : "Details"}
        </button>
        <ResolveButton {...props} />
      </td>
    </tr>
  );
}

function SecurityEventCard(props: EventPresentationProps) {
  const { event, locale } = props;
  const ar = locale === "ar";
  return (
    <article>
      <h2>{event.eventType}</h2>
      <p>{formatRiyadhInstant(event.createdAt, locale)}</p>
      <dl>
        <dt>{ar ? "المخاطر" : "Risk"}</dt>
        <dd>{event.riskLevel}</dd>
        <dt>{ar ? "الحالة" : "Status"}</dt>
        <dd>{event.resolvedAt === null ? "OPEN" : "RESOLVED"}</dd>
        <dt>{ar ? "المنفذ" : "Actor"}</dt>
        <dd>
          <bdi>{event.actorUserId ?? "—"}</bdi>
        </dd>
      </dl>
      <ResolveButton {...props} />
      <button type="button" onClick={() => props.onSelect?.(event)}>
        {ar ? "التفاصيل" : "Details"}
      </button>
    </article>
  );
}

interface EventPresentationProps {
  readonly event: SecurityEventViewModel;
  readonly locale: "ar" | "en";
  readonly mayResolve: boolean;
  readonly onResolve?: (eventId: string) => void;
  readonly onSelect?: (event: SecurityEventViewModel) => void;
}

function ResolveButton({
  event,
  locale,
  mayResolve,
  onResolve,
}: EventPresentationProps) {
  if (event.resolvedAt !== null || !mayResolve) return null;
  return (
    <button
      disabled={onResolve === undefined}
      onClick={() => onResolve?.(event.id)}
      type="button"
    >
      {locale === "ar" ? "وضع علامة كمحلول" : "Mark resolved"}
    </button>
  );
}

function stateMessage(
  kind: Exclude<SecurityEventsState["kind"], "success">,
  ar: boolean,
) {
  const messages = {
    loading: ["جارٍ تحميل أحداث الأمان", "Loading security events"],
    empty: ["لا توجد أحداث أمان", "No security events"],
    "filtered-empty": ["لا توجد نتائج مطابقة", "No matching security events"],
    "permission-limited": ["الوصول غير متاح", "Access is unavailable"],
    "not-found": ["الصفحة غير متاحة", "Page unavailable"],
    validation: ["تعذر التحقق من الطلب", "The request could not be validated"],
    conflict: ["تغير الحدث على الخادم", "The security event has changed"],
    "stale-version": ["البيانات المعروضة قديمة", "The displayed data is stale"],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": ["الخدمة غير متاحة", "The service is unavailable"],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["الوحدة غير مفعّلة", "The module is disabled"],
    submitting: ["جارٍ تنفيذ الإجراء", "Submitting action"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

export default SecurityEventsPage;
