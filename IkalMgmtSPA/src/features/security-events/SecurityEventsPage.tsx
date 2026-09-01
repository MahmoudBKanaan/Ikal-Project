import { useState, type ReactNode } from "react";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { useFocusLayer } from "@shared/ui/use-focus-layer";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import type { SecurityEventsState, SecurityEventViewModel } from "./model";

const riskOptions = [null, "LOW", "MEDIUM", "HIGH", "CRITICAL"] as const;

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
  const [filtersExpanded, setFiltersExpanded] = useState(true);
  const [pendingResolutionId, setPendingResolutionId] = useState<string | null>(
    null,
  );
  const activeFilterCount = [
    selectedRisk,
    selectedEventType,
    selectedStatus,
  ].filter((value) => value !== null && value.trim() !== "").length;
  const eventCount = state.kind === "success" ? state.events.length : 0;
  const activeScope = [
    scope.company,
    scope.legalEntity,
    scope.brand,
    scope.outlet,
    scope.kitchen,
  ]
    .reverse()
    .find((selection) => selection !== null)?.label;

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

      <header className="security-events-hero">
        <span aria-hidden="true" className="security-events-hero__icon">
          <ShieldIcon />
        </span>
        <div className="security-events-hero__copy">
          <span>{ar ? "المراقبة والاستجابة" : "Monitor and respond"}</span>
          <h1 id="security-events-title">
            {ar ? "أحداث الأمان" : "Security Events"}
          </h1>
          <p>
            {ar
              ? "راجع الحوادث والمخاطر ضمن نطاقك الحالي واستجب للأحداث المفتوحة بثقة."
              : "Review incidents and risks in the current scope and respond to open events with confidence."}
          </p>
        </div>
        <div
          aria-label={ar ? "ملخص الأحداث" : "Event summary"}
          className="security-events-hero__summary"
        >
          <strong>{String(eventCount)}</strong>
          <span>{ar ? "حدث ظاهر" : "visible events"}</span>
        </div>
      </header>

      <section
        aria-labelledby="security-event-filter-title"
        className="security-event-filter-card"
      >
        <header className="security-event-filter-card__header">
          <div className="security-event-filter-card__heading">
            <span
              aria-hidden="true"
              className="security-event-filter-card__icon"
            >
              <FilterIcon />
            </span>
            <div>
              <span>{ar ? "بحث مركز" : "Focused search"}</span>
              <h2 id="security-event-filter-title">
                {ar ? "تصفية أحداث الأمان" : "Filter security events"}
              </h2>
              <p>
                {ar ? "النطاق الحالي" : "Current scope"}: {activeScope ?? "—"}
              </p>
            </div>
          </div>
          <div className="security-event-filter-card__controls">
            {activeFilterCount > 0 ? (
              <span className="security-event-filter-card__count">
                {activeFilterCount} {ar ? "نشطة" : "active"}
              </span>
            ) : null}
            <button
              aria-controls="security-event-filter-fields"
              aria-expanded={filtersExpanded}
              className="security-event-filter-card__toggle"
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
                className="security-event-filter-card__chevron"
                data-expanded={filtersExpanded}
              >
                <ChevronIcon />
              </span>
            </button>
          </div>
        </header>

        {filtersExpanded ? (
          <div
            className="security-event-filters"
            id="security-event-filter-fields"
          >
            <section
              aria-labelledby="security-event-risk-title"
              className="security-event-risk-fieldset"
            >
              <h3
                className="security-event-risk-title"
                id="security-event-risk-title"
              >
                {ar ? "مستوى المخاطر" : "Risk level"}
              </h3>
              <div
                aria-labelledby="security-event-risk-title"
                className="security-event-risk-options"
                role="group"
              >
                {riskOptions.map((risk) => (
                  <button
                    aria-pressed={selectedRisk === risk}
                    disabled={onRiskChange === undefined}
                    key={risk ?? "all"}
                    onClick={() => onRiskChange?.(risk)}
                    type="button"
                  >
                    {risk === null
                      ? ar
                        ? "الكل"
                        : "All"
                      : operationalValueLabel(risk, ar)}
                  </button>
                ))}
              </div>
            </section>
            <div className="security-event-filter-fields">
              <label>
                <span className="visually-hidden">
                  {ar ? "نوع الحدث" : "Event type"}
                </span>
                <input
                  aria-label={ar ? "نوع الحدث" : "Event type"}
                  disabled={onEventTypeChange === undefined}
                  value={selectedEventType ?? ""}
                  onChange={(event) =>
                    onEventTypeChange?.(event.target.value.trim() || null)
                  }
                  placeholder={
                    ar ? "ابحث حسب نوع الحدث" : "Search by event type"
                  }
                />
              </label>
              <label className="security-event-select-control">
                <span className="visually-hidden">
                  {ar ? "الحالة" : "Status"}
                </span>
                <select
                  aria-label={ar ? "الحالة" : "Status"}
                  disabled={onStatusChange === undefined}
                  value={selectedStatus ?? ""}
                  onChange={(event) =>
                    onStatusChange?.(event.target.value || null)
                  }
                >
                  <option value="">{ar ? "كل الحالات" : "All statuses"}</option>
                  <option value="OPEN">
                    {operationalValueLabel("OPEN", ar)}
                  </option>
                  <option value="RESOLVED">
                    {operationalValueLabel("RESOLVED", ar)}
                  </option>
                </select>
              </label>
            </div>
            <footer className="security-event-filters__actions">
              <button
                className="security-event-filter-clear"
                disabled={
                  activeFilterCount === 0 ||
                  (onRiskChange === undefined &&
                    onEventTypeChange === undefined &&
                    onStatusChange === undefined)
                }
                onClick={() => {
                  onRiskChange?.(null);
                  onEventTypeChange?.(null);
                  onStatusChange?.(null);
                }}
                type="button"
              >
                {ar ? "مسح الفلاتر" : "Clear filters"}
              </button>
            </footer>
          </div>
        ) : null}
      </section>

      {state.kind === "success" ? (
        <section
          aria-labelledby="security-event-list-title"
          className="security-event-list-card"
        >
          <header className="security-event-list-card__header">
            <div className="security-event-list-card__heading">
              <span
                aria-hidden="true"
                className="security-event-list-card__icon"
              >
                <SecurityListIcon />
              </span>
              <div>
                <span>{ar ? "سجل أمني" : "Security ledger"}</span>
                <h2 id="security-event-list-title">
                  {ar ? "قائمة أحداث الأمان" : "Security event list"}
                </h2>
                <p>
                  {ar
                    ? "الأحداث مرتبة زمنياً مع مستوى المخاطر وحالة الاستجابة."
                    : "Chronological events with risk level and response status."}
                </p>
              </div>
            </div>
            <span className="security-event-list-card__count">
              {String(state.events.length)} {ar ? "حدث" : "events"}
            </span>
          </header>
          <ul className="security-event-list">
            {state.events.map((event) => (
              <li key={event.id}>
                <SecurityEventCard
                  event={event}
                  locale={locale}
                  mayResolve={mayResolve}
                  onResolve={setPendingResolutionId}
                  {...(onSelect ? { onSelect } : {})}
                />
              </li>
            ))}
          </ul>
        </section>
      ) : (
        <div
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          aria-live="polite"
          className="security-events-state-card"
          role={isError(state.kind) ? "alert" : "status"}
        >
          <span aria-hidden="true">
            <ShieldIcon />
          </span>
          <p>{stateMessage(state.kind, ar)}</p>
        </div>
      )}

      {detail !== null ? (
        <SecurityEventDetailDialog
          detail={detail}
          locale={locale}
          {...(onCloseDetail ? { onClose: onCloseDetail } : {})}
        />
      ) : null}
      {pendingResolutionId !== null ? (
        <SecurityResolutionDialog
          eventId={pendingResolutionId}
          locale={locale}
          onCancel={() => {
            setPendingResolutionId(null);
          }}
          {...(onResolve ? { onResolve } : {})}
        />
      ) : null}
    </section>
  );
}

function SecurityEventCard(props: EventPresentationProps) {
  const { event, locale } = props;
  const ar = locale === "ar";
  const status = event.resolvedAt === null ? "OPEN" : "RESOLVED";
  return (
    <article
      className="security-event-card"
      data-risk={event.riskLevel.toLowerCase()}
    >
      <header className="security-event-card__header">
        <span aria-hidden="true" className="security-event-card__symbol">
          <ShieldIcon />
        </span>
        <div>
          <span className="security-event-card__eyebrow">
            {ar ? "حدث أمني" : "Security event"}
          </span>
          <h3>{operationalValueLabel(event.eventType, ar)}</h3>
          <time dateTime={event.createdAt}>
            {formatRiyadhInstant(event.createdAt, locale)}
          </time>
        </div>
        <span
          className="security-event-card__risk"
          data-risk={event.riskLevel.toLowerCase()}
        >
          {operationalValueLabel(event.riskLevel, ar)}
        </span>
      </header>
      <dl className="security-event-card__facts">
        <div>
          <dt>{ar ? "الحالة" : "Status"}</dt>
          <dd>
            <span
              className="security-event-status"
              data-status={status.toLowerCase()}
            >
              {operationalValueLabel(status, ar)}
            </span>
          </dd>
        </div>
        <div>
          <dt>{ar ? "المنفذ" : "Actor"}</dt>
          <dd>
            <SecurityEventIdentity
              displayName={event.actorDisplayName}
              email={event.actorEmail}
              locale={locale}
              userId={event.actorUserId}
            />
          </dd>
        </div>
        {event.resolvedAt !== null ? (
          <div>
            <dt>{ar ? "تمت المعالجة بواسطة" : "Resolved by"}</dt>
            <dd>
              <SecurityEventIdentity
                displayName={event.resolverDisplayName}
                email={event.resolverEmail}
                locale={locale}
                userId={event.resolvedBy}
              />
            </dd>
          </div>
        ) : null}
        <div>
          <dt>{ar ? "مرجع الطلب" : "Request reference"}</dt>
          <dd>
            <bdi>{event.requestId ?? "—"}</bdi>
          </dd>
        </div>
      </dl>
      <footer className="security-event-card__actions">
        <button
          className="security-event-card__details"
          disabled={props.onSelect === undefined}
          onClick={() => props.onSelect?.(event)}
          type="button"
        >
          {ar ? "عرض التفاصيل" : "View details"}
        </button>
        <ResolveButton {...props} />
      </footer>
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
      className="security-event-card__resolve"
      disabled={onResolve === undefined}
      onClick={() => onResolve?.(event.id)}
      type="button"
    >
      {locale === "ar" ? "وضع علامة كمحلول" : "Mark resolved"}
    </button>
  );
}

function SecurityEventDetailDialog({
  detail,
  locale,
  onClose,
}: {
  readonly detail: SecurityEventViewModel;
  readonly locale: "ar" | "en";
  readonly onClose?: () => void;
}) {
  const ar = locale === "ar";
  const close = onClose ?? (() => undefined);
  const dialogRef = useFocusLayer<HTMLDivElement>(close);
  const status = detail.resolvedAt === null ? "OPEN" : "RESOLVED";
  return (
    <div className="security-event-dialog-layer">
      <div
        aria-labelledby="security-event-detail-title"
        aria-modal="true"
        className="security-event-detail-dialog"
        ref={dialogRef}
        role="dialog"
        tabIndex={-1}
      >
        <header className="security-event-dialog__header">
          <span aria-hidden="true" className="security-event-dialog__icon">
            <ShieldIcon />
          </span>
          <div>
            <span>
              {ar ? "سجل أمني للقراءة فقط" : "Read-only security record"}
            </span>
            <h2 id="security-event-detail-title">
              {ar ? "تفاصيل حدث الأمان" : "Security event details"}
            </h2>
            <p>{operationalValueLabel(detail.eventType, ar)}</p>
          </div>
          <button
            aria-label={ar ? "إغلاق نافذة التفاصيل" : "Close details window"}
            className="security-event-dialog__close"
            disabled={!onClose}
            onClick={onClose}
            type="button"
          >
            <CloseIcon />
          </button>
        </header>
        <div className="security-event-detail-dialog__body">
          <div className="security-event-detail-dialog__summary">
            <span
              className="security-event-card__risk"
              data-risk={detail.riskLevel.toLowerCase()}
            >
              {operationalValueLabel(detail.riskLevel, ar)}
            </span>
            <span
              className="security-event-status"
              data-status={status.toLowerCase()}
            >
              {operationalValueLabel(status, ar)}
            </span>
          </div>
          <dl className="security-event-detail-dialog__facts">
            <Fact label={ar ? "الوقت" : "Time"}>
              {formatRiyadhInstant(detail.createdAt, locale)}
            </Fact>
            <Fact label={ar ? "المنفذ" : "Actor"}>
              <SecurityEventIdentity
                displayName={detail.actorDisplayName}
                email={detail.actorEmail}
                locale={locale}
                showIdentifier
                userId={detail.actorUserId}
              />
            </Fact>
            <Fact label={ar ? "عنوان IP" : "IP address"}>
              {ar ? "مقيّد وفق سياسة الخصوصية" : "Restricted by privacy policy"}
            </Fact>
            <Fact label={ar ? "معرّف الطلب" : "Request ID"}>
              <bdi>{detail.requestId ?? "—"}</bdi>
            </Fact>
            {detail.resolvedAt !== null ? (
              <>
                <Fact label={ar ? "وقت المعالجة" : "Resolved at"}>
                  {formatRiyadhInstant(detail.resolvedAt, locale)}
                </Fact>
                <Fact label={ar ? "تمت المعالجة بواسطة" : "Resolved by"}>
                  <SecurityEventIdentity
                    displayName={detail.resolverDisplayName}
                    email={detail.resolverEmail}
                    locale={locale}
                    showIdentifier
                    userId={detail.resolvedBy}
                  />
                </Fact>
                <Fact
                  className="security-event-detail-dialog__fact--wide"
                  label={ar ? "سبب المعالجة" : "Resolution reason"}
                >
                  {detail.resolutionReason ?? "—"}
                </Fact>
              </>
            ) : null}
          </dl>
        </div>
        <footer className="security-event-dialog__actions">
          <button
            className="security-event-dialog__done"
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

function SecurityEventIdentity({
  displayName,
  email,
  locale,
  showIdentifier = false,
  userId,
}: {
  readonly displayName: string | null;
  readonly email: string | null;
  readonly locale: "ar" | "en";
  readonly showIdentifier?: boolean;
  readonly userId: string | null;
}) {
  const ar = locale === "ar";
  if (userId === null) {
    return <span>{ar ? "النظام" : "System"}</span>;
  }
  const primary =
    displayName ?? email ?? (ar ? "مستخدم غير متاح" : "Unavailable user");
  return (
    <span className="security-event-identity">
      <strong>
        <bdi>{primary}</bdi>
      </strong>
      {email !== null && email !== primary ? (
        <small>
          <bdi>{email}</bdi>
        </small>
      ) : null}
      {showIdentifier ? (
        <small>
          {ar ? "معرّف المستخدم" : "User ID"}: <bdi>{userId}</bdi>
        </small>
      ) : null}
    </span>
  );
}

function Fact({
  children,
  className = "",
  label,
}: {
  readonly children: ReactNode;
  readonly className?: string;
  readonly label: string;
}) {
  return (
    <div className={className}>
      <dt>{label}</dt>
      <dd>{children}</dd>
    </div>
  );
}

function SecurityResolutionDialog({
  eventId,
  locale,
  onCancel,
  onResolve,
}: {
  readonly eventId: string;
  readonly locale: "ar" | "en";
  readonly onCancel: () => void;
  readonly onResolve?: (eventId: string, reason: string) => void;
}) {
  const ar = locale === "ar";
  const [reason, setReason] = useState("");
  const dialogRef = useFocusLayer<HTMLDivElement>(onCancel);
  const submit = () => {
    const normalized = reason.trim();
    if (normalized.length < 3 || onResolve === undefined) return;
    onResolve(eventId, normalized);
    onCancel();
  };
  return (
    <div className="security-event-dialog-layer security-event-dialog-layer--resolution">
      <div
        aria-labelledby="security-resolution-title"
        aria-modal="true"
        className="security-resolution-dialog"
        ref={dialogRef}
        role="dialog"
        tabIndex={-1}
      >
        <header className="security-event-dialog__header">
          <span aria-hidden="true" className="security-event-dialog__icon">
            <ResolveIcon />
          </span>
          <div>
            <span>{ar ? "إجراء أمني مسجل" : "Recorded security action"}</span>
            <h2 id="security-resolution-title">
              {ar ? "تأكيد المعالجة" : "Confirm resolution"}
            </h2>
            <p>
              {ar
                ? "سيُسجّل الخادم وقت المعالجة والمنفذ بشكل دائم."
                : "The server will permanently record the resolution time and resolver."}
            </p>
          </div>
          <button
            aria-label={ar ? "إغلاق نافذة المعالجة" : "Close resolution window"}
            className="security-event-dialog__close"
            onClick={onCancel}
            type="button"
          >
            <CloseIcon />
          </button>
        </header>
        <form
          className="security-resolution-dialog__form"
          onSubmit={(event) => {
            event.preventDefault();
            submit();
          }}
        >
          <label>
            <span>{ar ? "سبب المعالجة" : "Resolution reason"}</span>
            <textarea
              required
              minLength={3}
              maxLength={500}
              placeholder={
                ar
                  ? "وضّح الإجراء الذي تم اتخاذه والنتيجة"
                  : "Describe the action taken and the outcome"
              }
              value={reason}
              onChange={(event) => {
                setReason(event.target.value);
              }}
            />
          </label>
          <div className="security-resolution-dialog__counter">
            <span>{ar ? "3 أحرف على الأقل" : "At least 3 characters"}</span>
            <span>{reason.length}/500</span>
          </div>
          <footer className="security-event-dialog__actions">
            <button
              className="security-event-dialog__cancel"
              onClick={onCancel}
              type="button"
            >
              {ar ? "إلغاء" : "Cancel"}
            </button>
            <button
              className="security-event-dialog__confirm"
              disabled={onResolve === undefined || reason.trim().length < 3}
              type="submit"
            >
              {ar ? "تأكيد المعالجة" : "Confirm resolution"}
            </button>
          </footer>
        </form>
      </div>
    </div>
  );
}

function ShieldIcon() {
  return (
    <Icon
      paths={[
        "M12 3 5.5 5.7v5.8c0 4.1 2.7 7.8 6.5 9.5 3.8-1.7 6.5-5.4 6.5-9.5V5.7L12 3Z",
        "m9.2 12 1.8 1.8 3.9-4",
      ]}
    />
  );
}

function FilterIcon() {
  return <Icon paths={["M4 6h16M7 12h10M10 18h4"]} />;
}

function SecurityListIcon() {
  return <Icon paths={["M5 5h14v14H5zM8 9h8M8 12h8M8 15h5"]} />;
}

function ChevronIcon() {
  return <Icon paths={["m7 9.5 5 5 5-5"]} />;
}

function CloseIcon() {
  return <Icon paths={["m7 7 10 10M17 7 7 17"]} />;
}

function ResolveIcon() {
  return <Icon paths={["M12 3a9 9 0 1 0 9 9", "m9 12 2 2 5-5"]} />;
}

function Icon({ paths }: { readonly paths: readonly string[] }) {
  return (
    <svg focusable="false" viewBox="0 0 24 24">
      {paths.map((path) => (
        <path d={path} key={path} />
      ))}
    </svg>
  );
}

function isError(kind: Exclude<SecurityEventsState["kind"], "success">) {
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
