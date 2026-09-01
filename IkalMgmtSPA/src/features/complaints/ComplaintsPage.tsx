import { useState, type SyntheticEvent } from "react";
import {
  requestConfirmation,
  requestTextInput,
} from "@shared/ui/confirmation-flow";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import {
  permittedComplaintActions,
  complaintCategories,
  complaintStatuses,
  defaultComplaintQueueFilters,
  type ComplaintAction,
  type ComplaintDetail,
  type ComplaintQueueFilters,
  type ComplaintsState,
} from "./model";
import type { ComplaintMutation } from "./api";

export function ComplaintsPage({
  locale,
  scope,
  state = { kind: "disabled" },
  view = "list",
  filters = defaultComplaintQueueFilters,
  selected = null,
  canManage = false,
  submitting = false,
  attachmentError = false,
  onSelect,
  onApplyFilters,
  onMutate,
  onOpenAttachment,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: ComplaintsState;
  readonly view?: "list" | "detail";
  readonly filters?: ComplaintQueueFilters;
  readonly selected?: ComplaintDetail | null;
  readonly canManage?: boolean;
  readonly submitting?: boolean;
  readonly attachmentError?: boolean;
  readonly onSelect?: (complaintId: string) => void | Promise<void>;
  readonly onApplyFilters?: (filters: ComplaintQueueFilters) => void;
  readonly onMutate?: (mutation: ComplaintMutation) => Promise<void>;
  readonly onOpenAttachment?: (attachmentId: string) => Promise<void>;
}) {
  const ar = locale === "ar";
  const [filtersExpanded, setFiltersExpanded] = useState(false);
  const [draftFilters, setDraftFilters] = useState(filters);
  const [dateError, setDateError] = useState(false);
  void scope;
  const actions =
    selected === null
      ? []
      : permittedComplaintActions(selected.validActions, canManage);
  const complaintCount =
    state.kind === "success" ? state.complaints.length : null;
  const activeFilters = activeFilterCount(filters);
  const submitFilters = (
    event: SyntheticEvent<HTMLFormElement, SubmitEvent>,
  ) => {
    event.preventDefault();
    if (
      draftFilters.createdFrom &&
      draftFilters.createdTo &&
      draftFilters.createdFrom > draftFilters.createdTo
    ) {
      setDateError(true);
      return;
    }
    setDateError(false);
    onApplyFilters?.({ ...draftFilters, page: 0 });
  };
  return (
    <section aria-labelledby="complaints-title" className="complaints-page">
      <PageMeta
        breadcrumbs={
          view === "detail"
            ? ar
              ? ["الرئيسية", "الشكاوى", "التفاصيل"]
              : ["Home", "Complaints", "Detail"]
            : ar
              ? ["الرئيسية", "الشكاوى"]
              : ["Home", "Complaints"]
        }
        title={
          view === "detail"
            ? ar
              ? "تفاصيل الشكوى"
              : "Complaint detail"
            : ar
              ? "الشكاوى"
              : "Complaints"
        }
      />
      <header className="complaints-hero">
        <div className="complaints-hero__copy">
          <span className="complaints-eyebrow">
            {ar ? "رعاية العملاء" : "Customer care"}
          </span>
          <h1 id="complaints-title">
            {view === "detail"
              ? ar
                ? "تفاصيل الشكوى"
                : "Complaint detail"
              : ar
                ? "الشكاوى"
                : "Complaints"}
          </h1>
          <p>
            {ar
              ? view === "detail"
                ? "راجع تفاصيل الحالة ومراسلاتها وسجلها في صفحة مركزة."
                : "تابع كل حالة بوضوح، واستخدم المرشحات للوصول إلى الشكوى المطلوبة بسرعة."
              : view === "detail"
                ? "Review the case, its conversation, and its history in one focused view."
                : "Review every case and use focused filters to find the right complaint quickly."}
          </p>
        </div>
        {view === "list" ? (
          <div
            aria-label={ar ? "ملخص قائمة الشكاوى" : "Complaint queue summary"}
            className="complaints-hero__metric"
          >
            <span aria-hidden="true">✦</span>
            <strong>{complaintCount ?? "—"}</strong>
            <small>{ar ? "في القائمة الحالية" : "in the current queue"}</small>
          </div>
        ) : null}
      </header>
      <div className="complaints-layout">
        {view === "list" ? (
          <section
            aria-busy={state.kind === "loading" || state.kind === "submitting"}
            className="complaints-state"
            role={isErrorState(state.kind) ? "alert" : "status"}
          >
            <header className="complaints-panel-heading">
              <span
                aria-hidden="true"
                className="complaints-panel-heading__icon"
              >
                ◎
              </span>
              <div>
                <span className="complaints-eyebrow">
                  {ar ? "صندوق الحالات" : "Case inbox"}
                </span>
                <h2>{stateMessage(state.kind, ar)}</h2>
                <p>
                  {ar
                    ? "مرتبة لسرعة المراجعة مع إبراز الأولوية والحالة."
                    : "Organized for quick review with priority and status at a glance."}
                </p>
              </div>
              {complaintCount === null ? null : (
                <span className="complaints-count-chip">{complaintCount}</span>
              )}
            </header>
            <div className="complaint-filters">
              <button
                aria-controls="complaint-filter-panel"
                aria-expanded={filtersExpanded}
                aria-label={ar ? "تصفية الشكاوى" : "Filter complaints"}
                className="complaint-filters__toggle"
                onClick={() => {
                  setFiltersExpanded((expanded) => !expanded);
                }}
                type="button"
              >
                <span
                  aria-hidden="true"
                  className="complaint-filters__leading-icon"
                >
                  <FilterListIcon />
                </span>
                <span className="complaint-filters__toggle-label">
                  {ar ? "تصفية الشكاوى" : "Filter complaints"}
                </span>
                {activeFilters > 0 ? (
                  <span className="complaint-filter-count">
                    {activeFilters}
                  </span>
                ) : null}
                <span
                  aria-hidden="true"
                  className="complaint-filters__expand-icon"
                  data-expanded={filtersExpanded}
                >
                  <ChevronDownIcon />
                </span>
              </button>
              <form
                hidden={!filtersExpanded}
                id="complaint-filter-panel"
                onSubmit={submitFilters}
              >
                <label>
                  <span>{ar ? "الحالة" : "Status"}</span>
                  <select
                    onChange={(event) => {
                      setDraftFilters({
                        ...draftFilters,
                        status: (event.target.value ||
                          null) as ComplaintQueueFilters["status"],
                      });
                    }}
                    value={draftFilters.status ?? ""}
                  >
                    <option value="">
                      {ar ? "كل الحالات" : "All statuses"}
                    </option>
                    <option value="OPERATIONAL">
                      {ar ? "تشغيلية" : "Operational"}
                    </option>
                    {complaintStatuses.map((status) => (
                      <option key={status} value={status}>
                        {operationalValueLabel(status, ar)}
                      </option>
                    ))}
                  </select>
                </label>
                <label>
                  <span>{ar ? "الفئة" : "Category"}</span>
                  <select
                    onChange={(event) => {
                      setDraftFilters({
                        ...draftFilters,
                        category: (event.target.value ||
                          null) as ComplaintQueueFilters["category"],
                      });
                    }}
                    value={draftFilters.category ?? ""}
                  >
                    <option value="">
                      {ar ? "كل الفئات" : "All categories"}
                    </option>
                    {complaintCategories.map((category) => (
                      <option key={category} value={category}>
                        {operationalValueLabel(category, ar)}
                      </option>
                    ))}
                  </select>
                </label>
                <label>
                  <span>{ar ? "من تاريخ" : "Created from"}</span>
                  <input
                    onChange={(event) => {
                      setDraftFilters({
                        ...draftFilters,
                        createdFrom: event.target.value || null,
                      });
                    }}
                    type="date"
                    value={draftFilters.createdFrom ?? ""}
                  />
                </label>
                <label>
                  <span>{ar ? "إلى تاريخ" : "Created to"}</span>
                  <input
                    onChange={(event) => {
                      setDraftFilters({
                        ...draftFilters,
                        createdTo: event.target.value || null,
                      });
                    }}
                    type="date"
                    value={draftFilters.createdTo ?? ""}
                  />
                </label>
                <label>
                  <span>{ar ? "معرّف العميل" : "Customer ID"}</span>
                  <input
                    dir="ltr"
                    pattern="[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"
                    onChange={(event) => {
                      setDraftFilters({
                        ...draftFilters,
                        customerId: event.target.value.trim() || null,
                      });
                    }}
                    placeholder="UUID"
                    value={draftFilters.customerId ?? ""}
                  />
                </label>
                <label>
                  <span>{ar ? "معرّف المسؤول" : "Assignee ID"}</span>
                  <input
                    dir="ltr"
                    pattern="[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"
                    onChange={(event) => {
                      setDraftFilters({
                        ...draftFilters,
                        assignedTo: event.target.value.trim() || null,
                      });
                    }}
                    placeholder="UUID"
                    value={draftFilters.assignedTo ?? ""}
                  />
                </label>
                {dateError ? (
                  <p className="complaint-filter-error" role="alert">
                    {ar
                      ? "يجب أن يسبق تاريخ البداية تاريخ النهاية."
                      : "Created from must be on or before created to."}
                  </p>
                ) : null}
                <div className="complaint-filter-actions">
                  <button type="submit">
                    {ar ? "تطبيق المرشحات" : "Apply filters"}
                  </button>
                  <button
                    onClick={() => {
                      const reset = {
                        ...defaultComplaintQueueFilters,
                        brandId: filters.brandId,
                      };
                      setDateError(false);
                      setDraftFilters(reset);
                      onApplyFilters?.(reset);
                    }}
                    type="button"
                  >
                    {ar ? "إعادة ضبط المرشحات" : "Reset filters"}
                  </button>
                </div>
              </form>
            </div>
            {state.kind === "success" ? (
              <ul className="complaints-list">
                {state.complaints.map((complaint) => (
                  <li
                    data-selected={complaint.id === selected?.id}
                    key={complaint.id}
                  >
                    <header className="complaint-card__header">
                      <div>
                        <span className="complaint-category-chip">
                          {operationalValueLabel(complaint.category, ar)}
                        </span>
                        <h3>
                          <bdi>{complaint.subject}</bdi>
                        </h3>
                      </div>
                      <span
                        className="complaint-status-chip"
                        data-status={complaint.status}
                      >
                        {operationalValueLabel(complaint.status, ar)}
                      </span>
                    </header>
                    <p className="complaint-snippet">
                      <bdi>{complaint.descriptionSnippet}</bdi>
                    </p>
                    <dl className="complaint-card__facts">
                      <div>
                        <dt>{ar ? "الأولوية" : "Priority"}</dt>
                        <dd>
                          <span
                            className="complaint-priority-chip"
                            data-priority={complaint.priority}
                          >
                            {operationalValueLabel(complaint.priority, ar)}
                          </span>
                        </dd>
                      </div>
                      <div>
                        <dt>{ar ? "المسؤول" : "Assignee"}</dt>
                        <dd>
                          <bdi>{complaint.assignedTo ?? "—"}</bdi>
                        </dd>
                      </div>
                      <div>
                        <dt>{ar ? "المعرّف" : "Identifier"}</dt>
                        <dd className="complaint-card__identifier">
                          <bdi>{complaint.id}</bdi>
                        </dd>
                      </div>
                    </dl>
                    <footer className="complaint-card__footer">
                      <div>
                        <span>{ar ? "وقت الإنشاء" : "Created"}</span>
                        <time dateTime={complaint.createdAt}>
                          {formatRiyadhInstant(complaint.createdAt, locale)}
                        </time>
                      </div>
                      <button
                        disabled={onSelect === undefined}
                        onClick={() => {
                          void onSelect?.(complaint.id);
                        }}
                        type="button"
                      >
                        {ar ? "عرض التفاصيل" : "View detail"}
                        <span aria-hidden="true">→</span>
                      </button>
                    </footer>
                  </li>
                ))}
              </ul>
            ) : (
              <div className="complaints-state-visual">
                <span aria-hidden="true">◇</span>
                <p>
                  {ar
                    ? "ستظهر الحالات هنا فور توفرها في النطاق الحالي."
                    : "Cases will appear here as soon as they are available in the current scope."}
                </p>
              </div>
            )}
          </section>
        ) : null}
        {view === "detail" ? (
          <aside
            aria-label={ar ? "تفاصيل الشكوى" : "Complaint detail"}
            className="complaints-contract"
          >
            {selected === null ? (
              <div className="complaint-detail-empty">
                <span aria-hidden="true">⌁</span>
                <h2>{stateMessage(state.kind, ar)}</h2>
                <p>
                  {ar
                    ? "ستظهر تفاصيل الشكوى هنا بعد اكتمال التحميل."
                    : "Complaint details will appear here when loading completes."}
                </p>
              </div>
            ) : (
              <article className="complaint-detail">
                <header className="complaint-detail__header">
                  <span className="complaints-eyebrow">
                    {ar ? "نظرة عامة على الحالة" : "Case overview"}
                  </span>
                  <div className="complaint-detail__title-row">
                    <h2>
                      <bdi>{selected.subject}</bdi>
                    </h2>
                    <span
                      className="complaint-status-chip"
                      data-status={selected.status}
                    >
                      {operationalValueLabel(selected.status, ar)}
                    </span>
                  </div>
                  <p>
                    <bdi>{selected.description}</bdi>
                  </p>
                </header>
                <dl className="complaint-detail__facts">
                  <div>
                    <dt>{ar ? "الفئة" : "Category"}</dt>
                    <dd>{operationalValueLabel(selected.category, ar)}</dd>
                  </div>
                  <div>
                    <dt>{ar ? "الأولوية" : "Priority"}</dt>
                    <dd>
                      <span
                        className="complaint-priority-chip"
                        data-priority={selected.priority}
                      >
                        {operationalValueLabel(selected.priority, ar)}
                      </span>
                    </dd>
                  </div>
                  <div>
                    <dt>{ar ? "المسؤول" : "Assignee"}</dt>
                    <dd>
                      <bdi>{selected.assignedTo ?? "—"}</bdi>
                    </dd>
                  </div>
                </dl>
                <section
                  aria-labelledby="complaint-customer-title"
                  className="complaint-detail-section complaint-detail-section--customer"
                >
                  <header>
                    <span aria-hidden="true">
                      <ComplaintCreatorIcon />
                    </span>
                    <div>
                      <h3 id="complaint-customer-title">
                        {ar ? "معلومات مقدم الشكوى" : "Complaint creator"}
                      </h3>
                      <p>
                        {ar
                          ? "بيانات التواصل الخاصة بالعميل الذي أنشأ الشكوى"
                          : "Contact details for the customer who created this complaint"}
                      </p>
                    </div>
                  </header>
                  <dl className="complaint-customer-facts">
                    <div>
                      <dt>{ar ? "اسم المستخدم" : "User name"}</dt>
                      <dd>
                        <bdi>{selected.customerName ?? "—"}</bdi>
                      </dd>
                    </div>
                    <div>
                      <dt>{ar ? "البريد الإلكتروني" : "Email"}</dt>
                      <dd>
                        <bdi>{selected.customerEmail ?? "—"}</bdi>
                      </dd>
                    </div>
                    <div>
                      <dt>{ar ? "رقم الجوال" : "Mobile number"}</dt>
                      <dd>
                        <bdi>{selected.customerPhone ?? "—"}</bdi>
                      </dd>
                    </div>
                  </dl>
                </section>
                <section
                  aria-labelledby="complaint-thread-title"
                  className="complaint-detail-section complaint-detail-section--thread"
                >
                  <header>
                    <span aria-hidden="true">✦</span>
                    <div>
                      <h3 id="complaint-thread-title">
                        {ar ? "المراسلات" : "Message thread"}
                      </h3>
                      <p>
                        {ar
                          ? `${String(selected.messages.length)} رسالة في هذه الحالة`
                          : `${String(selected.messages.length)} messages in this case`}
                      </p>
                    </div>
                  </header>
                  {selected.messages.length === 0 ? (
                    <p className="complaint-section-empty">
                      {ar ? "لا توجد رسائل" : "No messages"}
                    </p>
                  ) : (
                    <ol className="complaint-thread">
                      {selected.messages.map((message) => (
                        <li
                          data-visibility={
                            message.customerVisible ? "customer" : "staff"
                          }
                          key={message.id}
                        >
                          <header>
                            <span className="complaint-visibility-chip">
                              {message.customerVisible
                                ? ar
                                  ? "ظاهرة للعميل"
                                  : "Customer-visible"
                                : ar
                                  ? "داخلية"
                                  : "Staff only"}
                            </span>
                            <time dateTime={message.createdAt}>
                              {formatRiyadhInstant(message.createdAt, locale)}
                            </time>
                          </header>
                          <p>
                            <bdi>{message.body}</bdi>
                          </p>
                        </li>
                      ))}
                    </ol>
                  )}
                </section>
                <section
                  aria-labelledby="complaint-history-title"
                  className="complaint-detail-section complaint-detail-section--history"
                >
                  <header>
                    <span aria-hidden="true">↻</span>
                    <div>
                      <h3 id="complaint-history-title">
                        {ar ? "سجل الحالة" : "Status history"}
                      </h3>
                      <p>
                        {ar
                          ? `${String(selected.statusHistory.length)} انتقالات مسجلة`
                          : `${String(selected.statusHistory.length)} recorded transitions`}
                      </p>
                    </div>
                  </header>
                  {selected.statusHistory.length === 0 ? (
                    <p className="complaint-section-empty">
                      {ar
                        ? "لا يوجد سجل انتقالات بعد"
                        : "No status transitions recorded yet"}
                    </p>
                  ) : (
                    <ol className="complaint-history">
                      {selected.statusHistory.map((entry) => (
                        <li key={entry.id}>
                          <strong>
                            {operationalValueLabel(entry.fromStatus, ar)} →{" "}
                            {operationalValueLabel(entry.toStatus, ar)}
                          </strong>
                          <time dateTime={entry.changedAt}>
                            {formatRiyadhInstant(entry.changedAt, locale)}
                          </time>
                        </li>
                      ))}
                    </ol>
                  )}
                </section>
                <section
                  aria-labelledby="complaint-attachments-title"
                  className="complaint-detail-section complaint-detail-section--attachments"
                >
                  <header>
                    <span aria-hidden="true">⌑</span>
                    <div>
                      <h3 id="complaint-attachments-title">
                        {ar ? "المرفقات" : "Attachments"}
                      </h3>
                      <p>
                        {ar
                          ? `${String(selected.attachments.length)} ملفات مرتبطة`
                          : `${String(selected.attachments.length)} linked files`}
                      </p>
                    </div>
                  </header>
                  {selected.attachments.length === 0 ? (
                    <p className="complaint-section-empty">
                      {ar ? "لا توجد مرفقات" : "No attachments"}
                    </p>
                  ) : (
                    <ul className="complaint-attachment-list">
                      {selected.attachments.map((attachment) => (
                        <li key={attachment.id}>
                          <div>
                            <bdi>{attachment.filename}</bdi>
                            <span>
                              {attachment.contentType} ·{" "}
                              {formatBytes(attachment.sizeBytes)}
                            </span>
                          </div>
                          {attachment.downloadable ? (
                            <button
                              disabled={onOpenAttachment === undefined}
                              onClick={() => {
                                void onOpenAttachment?.(attachment.id);
                              }}
                              type="button"
                            >
                              {ar ? "فتح المرفق" : "Open attachment"}
                            </button>
                          ) : (
                            <span className="complaint-scan-chip">
                              {ar ? "في انتظار الفحص" : "Scan not clean"}
                            </span>
                          )}
                        </li>
                      ))}
                    </ul>
                  )}
                  {attachmentError ? (
                    <p role="alert">
                      {ar
                        ? "تعذر فتح المرفق"
                        : "The attachment could not be opened"}
                    </p>
                  ) : null}
                </section>
                {canManage && onMutate !== undefined && actions.length > 0 ? (
                  <section
                    aria-label={ar ? "إجراءات الشكوى" : "Complaint actions"}
                    className="complaint-actions"
                  >
                    <header>
                      <span aria-hidden="true">⚡</span>
                      <div>
                        <h3>
                          {ar ? "الإجراءات المتاحة" : "Available actions"}
                        </h3>
                        <p>
                          {ar
                            ? "تظهر فقط الإجراءات المصرح بها لهذه الحالة."
                            : "Only actions authorized for this case are shown."}
                        </p>
                      </div>
                    </header>
                    <div className="complaint-actions__buttons">
                      {actions.includes("REPLY") ? (
                        <>
                          <ActionButton
                            disabled={submitting}
                            label={ar ? "رد للعميل" : "Reply to customer"}
                            onClick={() => runReply(ar, true, onMutate)}
                          />
                          <ActionButton
                            disabled={submitting}
                            label={ar ? "ملاحظة داخلية" : "Internal note"}
                            onClick={() => runReply(ar, false, onMutate)}
                          />
                        </>
                      ) : null}
                      {actions.includes("ASSIGN") ? (
                        <ActionButton
                          disabled={submitting}
                          label={ar ? "تعيين" : "Assign"}
                          onClick={() => runAssign(ar, onMutate)}
                        />
                      ) : null}
                      {actions.includes("UNASSIGN") ? (
                        <ActionButton
                          disabled={submitting}
                          label={ar ? "إلغاء التعيين" : "Unassign"}
                          onClick={() => runUnassign(ar, onMutate)}
                        />
                      ) : null}
                      {(["resolve", "reject", "close", "reopen"] as const)
                        .filter((action) =>
                          actions.includes(
                            action.toUpperCase() as ComplaintAction,
                          ),
                        )
                        .map((action) => (
                          <ActionButton
                            disabled={submitting}
                            key={action}
                            label={actionLabel(action, ar)}
                            onClick={() =>
                              runReasonedAction(ar, action, onMutate)
                            }
                          />
                        ))}
                    </div>
                  </section>
                ) : null}
              </article>
            )}
          </aside>
        ) : null}
      </div>
    </section>
  );
}

function ActionButton({
  label,
  disabled,
  onClick,
}: {
  readonly label: string;
  readonly disabled: boolean;
  readonly onClick: () => Promise<void>;
}) {
  return (
    <button
      disabled={disabled}
      onClick={() => {
        void onClick();
      }}
      type="button"
    >
      {label}
    </button>
  );
}

async function runReply(
  ar: boolean,
  customerVisible: boolean,
  onMutate: (mutation: ComplaintMutation) => Promise<void>,
) {
  const body = await requestTextInput({
    title: customerVisible
      ? ar
        ? "رد ظاهر للعميل"
        : "Customer-visible reply"
      : ar
        ? "ملاحظة داخلية"
        : "Internal staff note",
    consequence: customerVisible
      ? ar
        ? "سيظهر هذا الرد للعميل ويُرسل إشعار محلي دون تسجيل النص."
        : "This reply is visible to the customer and delivers a local notification without logging the text."
      : ar
        ? "تبقى هذه الملاحظة داخل الفريق ولن تظهر للعميل."
        : "This note stays staff-only and is not shown to the customer.",
    label: ar ? "نص الرد" : "Reply text",
    required: true,
    tone: customerVisible ? "customer" : "internal",
    icon: customerVisible ? "↗" : "✎",
    kind: "multiline",
    placeholder: customerVisible
      ? ar
        ? "اكتب ردًا واضحًا ومفيدًا للعميل…"
        : "Write a clear, helpful response to the customer…"
      : ar
        ? "أضف سياقًا أو توجيهًا للفريق…"
        : "Add context or guidance for the internal team…",
    helperText: customerVisible
      ? ar
        ? "سيتمكن العميل من قراءة هذا النص."
        : "The customer will be able to read this message."
      : ar
        ? "هذه الملاحظة مرئية للموظفين فقط."
        : "This note is visible to staff only.",
    maximumLength: 4000,
    submitLabel: customerVisible
      ? ar
        ? "مراجعة الرد"
        : "Review reply"
      : ar
        ? "مراجعة الملاحظة"
        : "Review note",
    cancelLabel: ar ? "إلغاء" : "Cancel",
    validationMessage: ar
      ? "اكتب نصًا قبل المتابعة."
      : "Enter a message before continuing.",
  });
  if (!body?.trim()) return;
  const confirmed = await requestConfirmation({
    title: ar ? "تأكيد الإرسال" : "Confirm reply",
    consequence: customerVisible
      ? ar
        ? "سيظهر الرد في خيط العميل."
        : "The reply will appear in the customer-visible thread."
      : ar
        ? "ستُحفظ الملاحظة للموظفين فقط."
        : "The note will be stored for staff only.",
  });
  if (!confirmed) return;
  await onMutate({
    action: "reply",
    body: body.trim(),
    customerVisible,
  });
}

async function runAssign(
  ar: boolean,
  onMutate: (mutation: ComplaintMutation) => Promise<void>,
) {
  const assigneeUserId = await requestTextInput({
    title: ar ? "تعيين الشكوى" : "Assign complaint",
    consequence: ar
      ? "أدخل معرّف المستخدم الداخلي المسؤول."
      : "Enter the internal assignee user identifier.",
    label: ar ? "معرّف المستخدم المسؤول" : "Assignee user ID",
    required: true,
    tone: "assignment",
    icon: "◎",
    kind: "single-line",
    inputDirection: "ltr",
    placeholder: "00000000-0000-0000-0000-000000000000",
    helperText: ar
      ? "استخدم معرّف المستخدم UUID كما يظهر في إدارة المستخدمين."
      : "Use the user UUID shown in user management.",
    maximumLength: 36,
    submitLabel: ar ? "مراجعة التعيين" : "Review assignment",
    cancelLabel: ar ? "إلغاء" : "Cancel",
    validationMessage: ar
      ? "أدخل معرّف المستخدم المسؤول."
      : "Enter the assignee user ID.",
  });
  if (!assigneeUserId?.trim()) return;
  const confirmed = await requestConfirmation({
    title: ar ? "تأكيد التعيين" : "Confirm assignment",
    consequence: ar
      ? "سيتم تعيين الشكوى داخل النطاق الحالي."
      : "The complaint will be assigned in the current authorized scope.",
  });
  if (!confirmed) return;
  await onMutate({
    action: "assign",
    assigneeUserId: assigneeUserId.trim(),
  });
}

async function runUnassign(
  ar: boolean,
  onMutate: (mutation: ComplaintMutation) => Promise<void>,
) {
  const confirmed = await requestConfirmation({
    title: ar ? "إلغاء التعيين" : "Unassign complaint",
    consequence: ar
      ? "ستصبح الشكوى بدون مسؤول."
      : "The complaint will have no assignee.",
  });
  if (!confirmed) return;
  await onMutate({ action: "unassign" });
}

async function runReasonedAction(
  ar: boolean,
  action: "resolve" | "reject" | "close" | "reopen",
  onMutate: (mutation: ComplaintMutation) => Promise<void>,
) {
  await requestConfirmation({
    title: actionLabel(action, ar),
    consequence: actionConsequence(action, ar),
    reason: { required: true, minimumLength: 1 },
    execute: async (reason) => {
      await onMutate({ action, reason });
    },
  });
}

function actionLabel(
  action: "resolve" | "reject" | "close" | "reopen",
  ar: boolean,
): string {
  const labels = {
    resolve: ["حل", "Resolve"],
    reject: ["رفض", "Reject"],
    close: ["إغلاق", "Close"],
    reopen: ["إعادة فتح معتمدة", "Approved reopen"],
  } as const;
  return labels[action][ar ? 0 : 1];
}

function actionConsequence(
  action: "resolve" | "reject" | "close" | "reopen",
  ar: boolean,
): string {
  const messages = {
    resolve: [
      "ستنتقل الشكوى إلى حالة محلولة. السبب يُحفظ في السجل دون تسجيل نص الشكوى.",
      "The complaint will move to resolved. The reason is stored in history without logging complaint text.",
    ],
    reject: [
      "ستنتقل الشكوى إلى حالة مرفوضة.",
      "The complaint will move to rejected.",
    ],
    close: [
      "الإغلاق نهائي ولا يمكن إعادة الفتح بعده.",
      "Closure is final; the complaint cannot be reopened afterwards.",
    ],
    reopen: [
      "إعادة الفتح المعتمدة تعيد الشكوى إلى قيد المراجعة.",
      "Approved reopen returns the complaint to in review.",
    ],
  } as const;
  return messages[action][ar ? 0 : 1];
}

function formatBytes(bytes: number): string {
  if (bytes < 1024) return `${String(bytes)} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

function activeFilterCount(filters: ComplaintQueueFilters): number {
  return [
    filters.customerId,
    filters.status,
    filters.category,
    filters.assignedTo,
    filters.createdFrom,
    filters.createdTo,
  ].filter(Boolean).length;
}

function FilterListIcon() {
  return (
    <svg viewBox="0 0 24 24">
      <path d="M4 6h16M7 12h10M10 18h4" />
    </svg>
  );
}

function ComplaintCreatorIcon() {
  return (
    <svg aria-hidden="true" viewBox="0 0 24 24">
      <path d="M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8Z" />
      <path d="M4.5 20a7.5 7.5 0 0 1 15 0" />
    </svg>
  );
}

function ChevronDownIcon() {
  return (
    <svg viewBox="0 0 24 24">
      <path d="m7 10 5 5 5-5" />
    </svg>
  );
}

function stateMessage(kind: ComplaintsState["kind"], ar: boolean): string {
  const messages = {
    loading: ["جارٍ تحميل الشكاوى", "Loading complaints"],
    empty: ["لا توجد شكاوى", "No complaints"],
    "filtered-empty": ["لا توجد نتائج مطابقة", "No matching complaints"],
    "permission-limited": [
      "الوصول غير متاح",
      "Complaint access is unavailable",
    ],
    validation: ["تعذر التحقق من الطلب", "The request could not be validated"],
    conflict: [
      "تغيرت الشكوى على الخادم",
      "The complaint changed on the server",
    ],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": [
      "خدمة الشكاوى غير متاحة",
      "Complaint service is unavailable",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: [
      "إدارة الشكاوى غير متاحة",
      "Complaint management is unavailable",
    ],
    submitting: ["جارٍ إرسال الطلب", "Submitting request"],
    "not-found": ["الصفحة غير متاحة", "Page unavailable"],
    success: ["قائمة الشكاوى", "Complaint list"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function isErrorState(kind: ComplaintsState["kind"]): boolean {
  return [
    "validation",
    "conflict",
    "rate-limited",
    "integration-error",
    "offline",
    "not-found",
  ].includes(kind);
}
export default ComplaintsPage;
