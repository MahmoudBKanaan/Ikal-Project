import { useState, type ReactNode, type SyntheticEvent } from "react";
import { requestConfirmation } from "@shared/ui/confirmation-flow";
import type { CurrentScope } from "@shared/scope/current-scope";
import { Scope } from "@shared/scope/scope-catalogue";
import { PageMeta } from "@shared/ui/PageMeta";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import { SpaLink } from "@shared/ui/SpaLink";
import {
  formatRiyadhInstant,
  parseRiyadhLocalDateTime,
  riyadhLocalDateTimeForInput,
} from "@shared/api/adapters/date-time";
import {
  allowedActions,
  scopeLabel,
  type BlacklistAction,
  type BlacklistCase,
  type BlacklistReasonCode,
  type BlacklistScopeType,
  type BlacklistStatus,
  type BlacklistViewState,
  type BlacklistWriteInput,
} from "./model";

export type BlacklistView = "queue" | "detail" | "editor";

type FilterBlacklistStatus = (status: BlacklistStatus | null) => void;
type RunBlacklistAction = (
  id: string,
  action: Exclude<BlacklistAction, "draft">,
  reason: string,
) => Promise<void>;
type SaveBlacklistDraft = (input: BlacklistWriteInput) => Promise<void>;

export interface BlacklistCustomerOption {
  readonly id: string;
  readonly fullName: string;
}

export type BlacklistCustomerOptionsState =
  "loading" | "success" | "empty" | "permission-limited" | "unavailable";

export function BlacklistPage({
  locale,
  scope,
  view,
  state,
  selected = null,
  canManage = false,
  submitting = false,
  editorCase = null,
  customerOptions = [],
  customerOptionsState = "success",
  onFilterStatus,
  statusFilter = null,
  onRunAction,
  onSaveDraft,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly view: BlacklistView;
  readonly state: BlacklistViewState;
  readonly selected?: BlacklistCase | null;
  readonly canManage?: boolean;
  readonly submitting?: boolean;
  readonly editorCase?: BlacklistCase | null;
  readonly customerOptions?: readonly BlacklistCustomerOption[];
  readonly customerOptionsState?: BlacklistCustomerOptionsState;
  readonly onFilterStatus?: FilterBlacklistStatus | undefined;
  readonly statusFilter?: BlacklistStatus | null;
  readonly onRunAction?: RunBlacklistAction | undefined;
  readonly onSaveDraft?: SaveBlacklistDraft | undefined;
}) {
  const ar = locale === "ar";
  const queueCases = state.kind === "success" ? state.cases : [];
  const activeCases = queueCases.filter(
    (item) => item.status === "ACTIVE",
  ).length;
  const draftCases = queueCases.filter(
    (item) => item.status === "DRAFT",
  ).length;
  return (
    <section
      aria-labelledby="blacklist-title"
      className="blacklist-page"
      data-query-scope={[
        scope.company?.id,
        scope.brand?.id,
        scope.outlet?.id,
        scope.kitchen?.id,
      ].join(":")}
    >
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "العملاء", "حالات التقييد"]
            : ["Home", "Customers", "Restriction cases"]
        }
        title={ar ? "حالات التقييد" : "Restriction cases"}
      />
      <header
        className={`blacklist-page-header ${
          view === "queue" ? "" : "blacklist-page-header--compact"
        }`}
      >
        <div className="blacklist-page-header__copy">
          <span className="blacklist-page-header__icon" aria-hidden="true">
            <svg viewBox="0 0 24 24">
              <path d="M12 2 3.5 5.8v5.7c0 5.3 3.6 9.1 8.5 10.5 4.9-1.4 8.5-5.2 8.5-10.5V5.8L12 2Zm0 2.2 6.5 2.9v4.4c0 4.1-2.6 7.1-6.5 8.4-3.9-1.3-6.5-4.3-6.5-8.4V7.1L12 4.2Zm-1 4.3v5h2v-5h-2Zm0 6.5v2h2v-2h-2Z" />
            </svg>
          </span>
          <div>
            <span className="blacklist-page-header__eyebrow">
              {ar ? "إدارة المخاطر" : "Risk management"}
            </span>
            <h1 id="blacklist-title">
              {ar ? "حالات تقييد العملاء" : "Customer restriction cases"}
            </h1>
            <p>
              {ar
                ? "راجع قرارات التقييد ونطاقاتها الدقيقة وحالة أهلية الطلب من مكان واحد."
                : "Review restriction decisions, exact scopes, and ordering eligibility in one place."}
            </p>
          </div>
        </div>
        {view === "queue" ? (
          <div
            aria-label={ar ? "ملخص حالات التقييد" : "Restriction case summary"}
            className="blacklist-page-header__metrics"
          >
            <QueueMetric
              label={ar ? "الإجمالي" : "Total"}
              value={queueCases.length}
            />
            <QueueMetric label={ar ? "نشطة" : "Active"} value={activeCases} />
            <QueueMetric label={ar ? "مسودات" : "Drafts"} value={draftCases} />
          </div>
        ) : null}
      </header>
      {view === "queue" ? (
        <QueueView
          ar={ar}
          canManage={canManage}
          locale={locale}
          onFilterStatus={onFilterStatus}
          onRunAction={onRunAction}
          scope={scope}
          state={state}
          statusFilter={statusFilter}
          submitting={submitting}
        />
      ) : null}
      {view === "detail" ? (
        <DetailView
          ar={ar}
          canManage={canManage}
          locale={locale}
          onRunAction={onRunAction}
          scope={scope}
          selected={selected}
          state={state}
          submitting={submitting}
        />
      ) : null}
      {view === "editor" ? (
        <EditorView
          ar={ar}
          customerOptions={customerOptions}
          customerOptionsState={customerOptionsState}
          editorCase={editorCase}
          key={`${editorCase?.id ?? "new"}:${scopeKey(scope)}`}
          locale={locale}
          onSaveDraft={onSaveDraft}
          scope={scope}
          submitting={submitting}
        />
      ) : null}
    </section>
  );
}

function QueueView({
  ar,
  locale,
  scope,
  state,
  statusFilter,
  canManage,
  submitting,
  onFilterStatus,
  onRunAction,
}: {
  readonly ar: boolean;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state: BlacklistViewState;
  readonly statusFilter: BlacklistStatus | null;
  readonly canManage: boolean;
  readonly submitting: boolean;
  readonly onFilterStatus?: FilterBlacklistStatus | undefined;
  readonly onRunAction?: RunBlacklistAction | undefined;
}) {
  const cases = state.kind === "success" ? state.cases : [];
  return (
    <div className="blacklist-queue">
      {state.kind === "success" ? null : (
        <div className="blacklist-queue__state">
          <p role={isError(state.kind) ? "alert" : "status"}>
            {stateMessage(state.kind, ar)}
          </p>
        </div>
      )}

      <section
        aria-label={ar ? "أدوات حالات التقييد" : "Restriction case tools"}
        className="blacklist-queue__toolbar"
      >
        <div className="blacklist-queue__filter-group">
          <span className="blacklist-queue__filter-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24">
              <path d="M4 5h16v2H4V5Zm3 6h10v2H7v-2Zm3 6h4v2h-4v-2Z" />
            </svg>
          </span>
          <label>
            <span>{ar ? "تصفية حسب الحالة" : "Filter by status"}</span>
            <select
              aria-label={ar ? "الحالة" : "Status"}
              onChange={(event) => {
                onFilterStatus?.(
                  event.currentTarget.value === ""
                    ? null
                    : (event.currentTarget.value as BlacklistStatus),
                );
              }}
              value={statusFilter ?? ""}
            >
              <option value="">{ar ? "جميع الحالات" : "All statuses"}</option>
              <option value="DRAFT">{ar ? "مسودة" : "Draft"}</option>
              <option value="ACTIVE">{ar ? "نشطة" : "Active"}</option>
              <option value="EXPIRED">{ar ? "منتهية" : "Expired"}</option>
              <option value="LIFTED">{ar ? "مرفوعة" : "Restored"}</option>
            </select>
          </label>
        </div>
        {canManage ? (
          <SpaLink
            className="blacklist-queue__create-link"
            href="/customers/blacklist/new"
          >
            <span aria-hidden="true">+</span>
            {ar ? "إنشاء مسودة حالة" : "Create draft case"}
          </SpaLink>
        ) : null}
      </section>

      {cases.length > 0 ? (
        <ul className="blacklist-queue__list">
          {cases.map((item) => (
            <li key={item.id}>
              <article
                className={`blacklist-queue-card blacklist-queue-card--${item.status.toLowerCase()} ${
                  item.restrictsOrdering
                    ? "blacklist-queue-card--restricting"
                    : "blacklist-queue-card--non-restricting"
                }`}
              >
                <header className="blacklist-queue-card__header">
                  <div className="blacklist-queue-card__identity">
                    <span
                      className="blacklist-queue-card__icon"
                      aria-hidden="true"
                    >
                      {reasonCodeIcon(item.reasonCode)}
                    </span>
                    <div>
                      <span className="blacklist-queue-card__eyebrow">
                        {reasonCodeLabel(item.reasonCode, ar)}
                      </span>
                      <h2>
                        <SpaLink href={`/customers/blacklist/${item.id}`}>
                          {item.caseName}
                        </SpaLink>
                      </h2>
                      <p>
                        {ar ? "العميل" : "Customer"}:{" "}
                        <bdi>{item.customerName}</bdi>
                      </p>
                    </div>
                  </div>
                  <span
                    className={`blacklist-queue-card__status blacklist-queue-card__status--${item.status.toLowerCase()}`}
                  >
                    <span aria-hidden="true" />
                    {statusLabel(item.status, ar)}
                  </span>
                </header>

                <div className="blacklist-queue-card__body">
                  <section
                    className={`blacklist-queue-card__eligibility ${
                      item.restrictsOrdering
                        ? "blacklist-queue-card__eligibility--blocked"
                        : "blacklist-queue-card__eligibility--allowed"
                    }`}
                  >
                    <span aria-hidden="true">
                      {item.restrictsOrdering ? "!" : "✓"}
                    </span>
                    <div>
                      <strong>
                        {item.restrictsOrdering
                          ? ar
                            ? "الطلب محظور"
                            : "Ordering blocked"
                          : ar
                            ? "الطلب متاح"
                            : "Ordering allowed"}
                      </strong>
                      <p>
                        {ar
                          ? "يُطبّق القرار في النطاق الدقيق المعروض أدناه."
                          : "The decision applies in the exact scope shown below."}
                      </p>
                    </div>
                  </section>
                  <CaseFields
                    ar={ar}
                    item={item}
                    locale={locale}
                    scope={scope}
                  />
                </div>

                <footer className="blacklist-queue-card__actions">
                  <SpaLink
                    className="blacklist-queue-card__view-link"
                    href={`/customers/blacklist/${item.id}`}
                  >
                    {ar ? "عرض التفاصيل" : "View details"}
                  </SpaLink>
                  <div>
                    <ActionButtons
                      ar={ar}
                      canManage={canManage}
                      item={item}
                      locale={locale}
                      onRunAction={onRunAction}
                      scope={scope}
                      submitting={submitting}
                    />
                  </div>
                </footer>
              </article>
            </li>
          ))}
        </ul>
      ) : null}
    </div>
  );
}

function DetailView({
  ar,
  locale,
  scope,
  state,
  selected,
  canManage,
  submitting,
  onRunAction,
}: {
  readonly ar: boolean;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state: BlacklistViewState;
  readonly selected: BlacklistCase | null;
  readonly canManage: boolean;
  readonly submitting: boolean;
  readonly onRunAction?: RunBlacklistAction | undefined;
}) {
  if (selected === null) {
    return (
      <p role={isError(state.kind) ? "alert" : "status"}>
        {stateMessage(state.kind === "success" ? "not-found" : state.kind, ar)}
      </p>
    );
  }
  return (
    <article className="blacklist-detail">
      <header className="blacklist-detail__hero">
        <div className="blacklist-detail__hero-copy">
          <span className="blacklist-detail__hero-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24">
              <path d="M12 2 3.5 5.8v5.7c0 5.3 3.6 9.1 8.5 10.5 4.9-1.4 8.5-5.2 8.5-10.5V5.8L12 2Zm0 2.2 6.5 2.9v4.4c0 4.1-2.6 7.1-6.5 8.4-3.9-1.3-6.5-4.3-6.5-8.4V7.1L12 4.2Zm-1 4.3v5h2v-5h-2Zm0 6.5v2h2v-2h-2Z" />
            </svg>
          </span>
          <div>
            <span className="blacklist-detail__eyebrow">
              {ar ? "حالة تقييد العميل" : "Customer restriction case"}
            </span>
            <h2>{reasonCodeLabel(selected.reasonCode, ar)}</h2>
            <p>
              {ar
                ? "قرار خاضع للمراجعة ويُطبّق ضمن النطاق المحدد فقط."
                : "A reviewable decision applied only within the selected exact scope."}
            </p>
          </div>
        </div>
        <span
          className={`blacklist-detail__status blacklist-detail__status--${selected.status.toLowerCase()}`}
        >
          <span aria-hidden="true" />
          {statusLabel(selected.status, ar)}
        </span>
      </header>

      <div className="blacklist-detail__body">
        <section
          aria-labelledby="blacklist-eligibility-heading"
          className={`blacklist-detail__eligibility ${
            selected.restrictsOrdering
              ? "blacklist-detail__eligibility--blocked"
              : "blacklist-detail__eligibility--allowed"
          }`}
        >
          <span
            className="blacklist-detail__eligibility-icon"
            aria-hidden="true"
          >
            {selected.restrictsOrdering ? "!" : "✓"}
          </span>
          <div>
            <span>{ar ? "أهلية الطلب" : "Ordering eligibility"}</span>
            <h3 id="blacklist-eligibility-heading">
              {selected.restrictsOrdering
                ? ar
                  ? "الطلب محظور في هذا النطاق"
                  : "Ordering is blocked in this scope"
                : ar
                  ? "الطلب متاح"
                  : "Ordering is allowed"}
            </h3>
            <p>
              {selected.restrictsOrdering
                ? ar
                  ? "لا يمتد هذا التقييد تلقائيًا إلى النطاقات الأخرى."
                  : "This restriction does not automatically inherit into other scopes."
                : ar
                  ? "هذه الحالة لا تمنع العميل حاليًا من إنشاء الطلبات."
                  : "This case does not currently prevent the customer from placing orders."}
            </p>
          </div>
        </section>

        <div className="blacklist-detail__grid">
          <DetailCard
            ar={ar}
            description={
              ar
                ? "هوية العميل وحدود التطبيق"
                : "Customer identity and application boundary"
            }
            index="01"
            title={ar ? "العميل والنطاق" : "Customer and scope"}
          >
            <DetailField
              label={ar ? "اسم العميل" : "Customer name"}
              value={selected.customerName}
            />
            <DetailField
              label={ar ? "البريد الإلكتروني" : "Customer email"}
              value={
                selected.customerEmail ??
                (ar ? "البريد الإلكتروني غير متاح" : "Email unavailable")
              }
            />
            <DetailField
              label={ar ? "معرّف العميل" : "Customer ID"}
              value={selected.customerId}
            />
            <DetailField
              label={ar ? "النطاق الدقيق" : "Exact scope"}
              value={`${operationalValueLabel(selected.scopeType, ar)} — ${scopeLabel(
                scope,
                selected.scopeType,
                selected.scopeId,
                locale,
              )}`}
            />
          </DetailCard>

          <DetailCard
            ar={ar}
            description={
              ar ? "الأساس الموثق للقرار" : "Documented basis for the decision"
            }
            index="02"
            title={ar ? "أساس القرار" : "Decision basis"}
          >
            <DetailField
              label={ar ? "اسم الحالة" : "Case name"}
              value={selected.caseName}
              wide
            />
            <DetailField
              label={ar ? "التصنيف" : "Classification"}
              value={reasonCodeLabel(selected.reasonCode, ar)}
            />
            <DetailField
              label={ar ? "السبب" : "Reason"}
              value={selected.reason}
            />
            <DetailField
              label={ar ? "الدليل" : "Evidence"}
              value={selected.evidence}
              wide
            />
          </DetailCard>

          <DetailCard
            ar={ar}
            description={
              ar
                ? "بداية ونهاية سريان الحالة"
                : "When this case takes and loses effect"
            }
            index="03"
            title={ar ? "فترة السريان" : "Validity window"}
          >
            <DetailField
              label={ar ? "تاريخ البدء" : "Starts"}
              value={
                selected.startsAt
                  ? formatRiyadhInstant(selected.startsAt, locale)
                  : ar
                    ? "عند التفعيل"
                    : "On activation"
              }
            />
            <DetailField
              label={ar ? "تاريخ الانتهاء" : "Ends"}
              value={
                selected.endsAt
                  ? formatRiyadhInstant(selected.endsAt, locale)
                  : ar
                    ? "بدون تاريخ انتهاء"
                    : "No end date"
              }
            />
          </DetailCard>

          <DetailCard
            ar={ar}
            description={
              ar
                ? "سجل المراجعة والإصدار"
                : "Review ownership and record version"
            }
            index="04"
            title={ar ? "المراجعة والتدقيق" : "Review and audit"}
          >
            <DetailField
              label={ar ? "المراجع" : "Reviewer"}
              value={
                selected.reviewerEmail ?? (ar ? "غير معيّن" : "Unassigned")
              }
            />
            <DetailField
              label={ar ? "أنشأها" : "Created by"}
              value={
                selected.createdByEmail ?? (ar ? "غير متاح" : "Unavailable")
              }
            />
            <DetailField
              label={ar ? "تاريخ الإنشاء" : "Created at"}
              value={
                selected.createdAt
                  ? formatRiyadhInstant(selected.createdAt, locale)
                  : ar
                    ? "غير متاح"
                    : "Unavailable"
              }
            />
            <DetailField
              label={ar ? "الإصدار" : "Version"}
              value={String(selected.version)}
            />
          </DetailCard>
        </div>
      </div>

      <footer className="blacklist-detail__actions">
        <div>
          <span>{ar ? "الإجراءات المتاحة" : "Available actions"}</span>
          <p>
            {ar
              ? "تتطلب تغييرات الحالة تأكيدًا وسببًا مسجلاً للتدقيق."
              : "State changes require confirmation and an auditable reason."}
          </p>
        </div>
        <div className="blacklist-detail__action-buttons">
          {canManage && selected.status === "DRAFT" ? (
            <SpaLink
              className="blacklist-detail__edit-link"
              href={`/customers/blacklist/${selected.id}/edit`}
            >
              {ar ? "تعديل المسودة" : "Edit draft"}
            </SpaLink>
          ) : null}
          <ActionButtons
            ar={ar}
            canManage={canManage}
            item={selected}
            locale={locale}
            onRunAction={onRunAction}
            scope={scope}
            submitting={submitting}
          />
        </div>
      </footer>
    </article>
  );
}

function DetailCard({
  ar,
  index,
  title,
  description,
  children,
}: {
  readonly ar: boolean;
  readonly index: string;
  readonly title: string;
  readonly description: string;
  readonly children: ReactNode;
}) {
  return (
    <section className="blacklist-detail-card">
      <header className="blacklist-detail-card__header">
        <span aria-hidden="true">{index}</span>
        <div>
          <h3>{title}</h3>
          <p>{description}</p>
        </div>
      </header>
      <dl className="blacklist-detail-card__data" dir={ar ? "rtl" : "ltr"}>
        {children}
      </dl>
    </section>
  );
}

function DetailField({
  label,
  value,
  wide = false,
}: {
  readonly label: string;
  readonly value: string;
  readonly wide?: boolean;
}) {
  return (
    <div
      className={
        wide
          ? "blacklist-detail-field blacklist-detail-field--wide"
          : "blacklist-detail-field"
      }
    >
      <dt>{label}</dt>
      <dd>
        <bdi>{value}</bdi>
      </dd>
    </div>
  );
}

function QueueMetric({
  label,
  value,
}: {
  readonly label: string;
  readonly value: number;
}) {
  return (
    <span className="blacklist-page-metric">
      <strong>{value}</strong>
      <span>{label}</span>
    </span>
  );
}

function EditorView({
  ar,
  locale,
  scope,
  editorCase,
  customerOptions,
  customerOptionsState,
  submitting,
  onSaveDraft,
}: {
  readonly ar: boolean;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly editorCase: BlacklistCase | null;
  readonly customerOptions: readonly BlacklistCustomerOption[];
  readonly customerOptionsState: BlacklistCustomerOptionsState;
  readonly submitting: boolean;
  readonly onSaveDraft?: SaveBlacklistDraft | undefined;
}) {
  const selected = selectedScopeDefaults(scope, editorCase);
  const scopeChoices = editorScopeChoices(scope, selected, locale);
  const [scopeType, setScopeType] = useState<BlacklistScopeType>(selected.type);
  const [customerId, setCustomerId] = useState(editorCase?.customerId ?? "");
  const [startsAt, setStartsAt] = useState(
    editorCase?.startsAt
      ? riyadhLocalDateTimeForInput(editorCase.startsAt)
      : "",
  );
  const [endsAt, setEndsAt] = useState(
    editorCase?.endsAt ? riyadhLocalDateTimeForInput(editorCase.endsAt) : "",
  );
  const selectedScope =
    scopeChoices.find((choice) => choice.type === scopeType) ?? scopeChoices[0];
  const selectedCustomer = customerOptions.find(
    (customer) => customer.id === customerId,
  );
  const customerSelectionUnavailable =
    customerOptionsState !== "success" || customerOptions.length === 0;
  return (
    <form
      className="blacklist-case-editor"
      onSubmit={(event: SyntheticEvent<HTMLFormElement>) => {
        event.preventDefault();
        const data = new FormData(event.currentTarget);
        const localStartsAt = text(data.get("startsAt"));
        const localEndsAt = text(data.get("endsAt"));
        if (
          localStartsAt !== "" &&
          localEndsAt !== "" &&
          localEndsAt <= localStartsAt
        ) {
          return;
        }
        const input: BlacklistWriteInput = {
          customerId: text(data.get("customerId")),
          caseName: text(data.get("caseName")),
          scopeType: text(data.get("scopeType")) as BlacklistScopeType,
          scopeId: text(data.get("scopeId")),
          reasonCode: text(data.get("reasonCode")) as BlacklistReasonCode,
          reason: text(data.get("reason")),
          evidence: text(data.get("evidence")),
          startsAt: localDateTimeForRequest(localStartsAt),
          endsAt: localDateTimeForRequest(localEndsAt),
        };
        if (
          input.customerId === "" ||
          input.caseName === "" ||
          input.scopeId === "" ||
          input.reason === "" ||
          input.evidence === ""
        ) {
          return;
        }
        void confirmDraft(ar, locale, scope, input, onSaveDraft);
      }}
    >
      <fieldset
        className="blacklist-editor-card"
        disabled={submitting || onSaveDraft === undefined}
      >
        <legend className="visually-hidden">
          {ar ? "محرر الحالة" : "Case editor"}
        </legend>
        <header className="blacklist-editor-card__header">
          <div className="blacklist-editor-card__heading">
            <span className="blacklist-editor-card__icon" aria-hidden="true">
              <svg viewBox="0 0 24 24">
                <path d="M12 2 4.5 5.3v5.1c0 5.1 3.2 9.8 7.5 11.6 4.3-1.8 7.5-6.5 7.5-11.6V5.3L12 2Zm0 2.2 5.5 2.4v3.8c0 3.9-2.3 7.7-5.5 9.3-3.2-1.6-5.5-5.4-5.5-9.3V6.6L12 4.2Z" />
              </svg>
            </span>
            <div>
              <span className="blacklist-editor-card__eyebrow">
                {editorCase === null
                  ? ar
                    ? "حالة جديدة"
                    : "New case"
                  : ar
                    ? "مسودة حالة"
                    : "Draft case"}
              </span>
              <h2>{ar ? "محرر الحالة" : "Case editor"}</h2>
              <p>
                {ar
                  ? "حدّد العميل ونطاق التقييد، ثم وثّق القرار وفترة سريانه."
                  : "Define the customer and restriction scope, then document the decision and its active window."}
              </p>
            </div>
          </div>
          <span className="blacklist-editor-card__status">
            <span aria-hidden="true" />
            {ar ? "مسودة" : "Draft"}
          </span>
        </header>

        <div className="blacklist-editor-card__body">
          <section
            aria-labelledby="blacklist-subject-heading"
            className="blacklist-editor-section"
          >
            <header className="blacklist-editor-section__header">
              <span aria-hidden="true">01</span>
              <div>
                <h3 id="blacklist-subject-heading">
                  {ar ? "العميل والنطاق" : "Subject and scope"}
                </h3>
                <p>
                  {ar
                    ? "عيّن العميل وحدود تطبيق التقييد بدقة."
                    : "Identify the customer and the exact boundary of the restriction."}
                </p>
              </div>
            </header>
            <div className="blacklist-editor-grid blacklist-editor-grid--subject">
              <label className="blacklist-editor-field">
                <span>{ar ? "اسم العميل" : "Customer name"}</span>
                <select
                  aria-label={ar ? "اسم العميل" : "Customer name"}
                  disabled={customerSelectionUnavailable}
                  onChange={(event) => {
                    setCustomerId(event.currentTarget.value);
                  }}
                  required
                  value={customerId}
                >
                  <option value="">
                    {customerOptionPlaceholder(ar, customerOptionsState)}
                  </option>
                  {customerId !== "" && selectedCustomer === undefined ? (
                    <option value={customerId}>
                      {ar ? "العميل الحالي" : "Current customer"} · {customerId}
                    </option>
                  ) : null}
                  {customerOptions.map((customer) => (
                    <option key={customer.id} value={customer.id}>
                      {customer.fullName}
                    </option>
                  ))}
                </select>
                <small>
                  {ar
                    ? "العملاء المتاحون في نطاق الإدارة المحدد"
                    : "Customers available in the selected management scope"}
                </small>
              </label>
              <label className="blacklist-editor-field">
                <span>{ar ? "معرّف العميل" : "Customer ID"}</span>
                <input
                  aria-label={ar ? "معرّف العميل" : "Customer ID"}
                  name="customerId"
                  readOnly
                  required
                  value={customerId}
                />
                <small>
                  {ar
                    ? "مشتق تلقائياً من اسم العميل"
                    : "Derived automatically from the customer name"}
                </small>
              </label>
              <label className="blacklist-editor-field">
                <span>{ar ? "نوع النطاق" : "Scope type"}</span>
                <select
                  aria-label={ar ? "نوع النطاق" : "Scope type"}
                  name="scopeType"
                  onChange={(event) => {
                    setScopeType(
                      event.currentTarget.value as BlacklistScopeType,
                    );
                    setCustomerId("");
                  }}
                  required
                  value={scopeType}
                >
                  {scopeChoices.map((choice) => (
                    <option key={choice.type} value={choice.type}>
                      {choice.label}
                    </option>
                  ))}
                </select>
                <small>
                  {ar
                    ? "يحدد نطاق قائمة العملاء ومعرّف النطاق"
                    : "Filters the customer list and determines the scope ID"}
                </small>
              </label>
              <label className="blacklist-editor-field">
                <span>{ar ? "معرّف النطاق" : "Scope ID"}</span>
                <input
                  aria-label={ar ? "معرّف النطاق" : "Scope ID"}
                  name="scopeId"
                  readOnly
                  required
                  value={selectedScope?.id ?? ""}
                />
                <small>
                  {ar
                    ? "مشتق تلقائياً من نوع النطاق"
                    : "Derived automatically from the scope type"}
                </small>
              </label>
            </div>
          </section>

          <section
            aria-labelledby="blacklist-decision-heading"
            className="blacklist-editor-section"
          >
            <header className="blacklist-editor-section__header">
              <span aria-hidden="true">02</span>
              <div>
                <h3 id="blacklist-decision-heading">
                  {ar ? "أساس القرار" : "Decision basis"}
                </h3>
                <p>
                  {ar
                    ? "سجّل سبباً واضحاً ودليلاً يمكن للمراجع التحقق منه."
                    : "Record a clear rationale and evidence a reviewer can verify."}
                </p>
              </div>
            </header>
            <div className="blacklist-editor-grid">
              <label className="blacklist-editor-field blacklist-editor-field--wide">
                <span>{ar ? "اسم الحالة" : "Case name"}</span>
                <input
                  aria-label={ar ? "اسم الحالة" : "Case name"}
                  defaultValue={editorCase?.caseName ?? ""}
                  maxLength={160}
                  name="caseName"
                  placeholder={
                    ar
                      ? "مثال: إساءة استخدام متكررة للطلبات"
                      : "For example: Repeated order abuse"
                  }
                  required
                />
                <small>
                  {ar
                    ? "اسم واضح ومختصر يساعد على تمييز الحالة"
                    : "A short, clear name that identifies this case"}
                </small>
              </label>
              <label className="blacklist-editor-field">
                <span>{ar ? "سبب التصنيف" : "Reason code"}</span>
                <select
                  aria-label={ar ? "سبب التصنيف" : "Reason code"}
                  defaultValue={editorCase?.reasonCode ?? "FRAUD"}
                  name="reasonCode"
                  required
                >
                  {(
                    ["FRAUD", "ABUSE", "PAYMENT", "POLICY", "OTHER"] as const
                  ).map((reasonCode) => (
                    <option key={reasonCode} value={reasonCode}>
                      {operationalValueLabel(reasonCode, ar)}
                    </option>
                  ))}
                </select>
              </label>
              <label className="blacklist-editor-field blacklist-editor-field--wide">
                <span>{ar ? "السبب" : "Reason"}</span>
                <textarea
                  aria-label={ar ? "السبب" : "Reason"}
                  defaultValue={editorCase?.reason ?? ""}
                  name="reason"
                  required
                  rows={4}
                />
                <small>
                  {ar
                    ? "اشرح القرار بلغة موضوعية ومباشرة"
                    : "Explain the decision in objective, direct language"}
                </small>
              </label>
              <label className="blacklist-editor-field blacklist-editor-field--wide">
                <span>{ar ? "الدليل" : "Evidence"}</span>
                <textarea
                  aria-label={ar ? "الدليل" : "Evidence"}
                  defaultValue={editorCase?.evidence ?? ""}
                  name="evidence"
                  required
                  rows={4}
                />
                <small>
                  {ar
                    ? "أضف مرجع التحقيق أو ملخص الدليل"
                    : "Add the investigation reference or an evidence summary"}
                </small>
              </label>
            </div>
          </section>

          <section
            aria-labelledby="blacklist-validity-heading"
            className="blacklist-editor-section"
          >
            <header className="blacklist-editor-section__header">
              <span aria-hidden="true">03</span>
              <div>
                <h3 id="blacklist-validity-heading">
                  {ar ? "فترة السريان" : "Active window"}
                </h3>
                <p>
                  {ar
                    ? "اترك البداية فارغة لبدء التقييد عند التفعيل."
                    : "Leave the start empty for the restriction to begin on activation."}
                </p>
              </div>
            </header>
            <div className="blacklist-editor-grid">
              <label className="blacklist-editor-field">
                <span>{ar ? "يبدأ" : "Starts"}</span>
                <input
                  aria-label={ar ? "يبدأ" : "Starts"}
                  name="startsAt"
                  onChange={(event) => {
                    setStartsAt(event.currentTarget.value);
                  }}
                  step="60"
                  type="datetime-local"
                  value={startsAt}
                />
                <small>
                  {ar ? "اختياري — بتوقيت الرياض" : "Optional — Riyadh time"}
                </small>
              </label>
              <label className="blacklist-editor-field">
                <span>{ar ? "ينتهي" : "Ends"}</span>
                <input
                  aria-label={ar ? "ينتهي" : "Ends"}
                  min={startsAt || undefined}
                  name="endsAt"
                  onChange={(event) => {
                    setEndsAt(event.currentTarget.value);
                  }}
                  step="60"
                  type="datetime-local"
                  value={endsAt}
                />
                <small>
                  {ar ? "اختياري — بتوقيت الرياض" : "Optional — Riyadh time"}
                </small>
              </label>
            </div>
          </section>
        </div>

        <footer className="blacklist-editor-card__actions">
          <p>
            {ar
              ? "سيتم حفظ الحالة كمسودة ولن تؤثر على الطلبات حتى يتم تفعيلها."
              : "This saves as a draft and will not affect ordering until activated."}
          </p>
          <div>
            <SpaLink href="/customers/blacklist">
              {ar ? "إلغاء" : "Cancel"}
            </SpaLink>
            <button type="submit">
              {submitting
                ? ar
                  ? "جارٍ الحفظ…"
                  : "Saving…"
                : ar
                  ? "حفظ المسودة"
                  : "Save draft"}
            </button>
          </div>
        </footer>
      </fieldset>
    </form>
  );
}

function CaseFields({
  ar,
  item,
  locale,
  scope,
}: {
  readonly ar: boolean;
  readonly item: BlacklistCase;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
}) {
  return (
    <dl className="blacklist-case-data-grid">
      <div className="blacklist-case-field">
        <dt>{ar ? "النطاق" : "Scope"}</dt>
        <dd>
          <bdi>
            {operationalValueLabel(item.scopeType, ar)} —{" "}
            {scopeLabel(scope, item.scopeType, item.scopeId, locale)}
          </bdi>
        </dd>
      </div>
      <div className="blacklist-case-field blacklist-case-field--wide">
        <dt>{ar ? "السبب" : "Reason"}</dt>
        <dd>{item.reason}</dd>
      </div>
      <div className="blacklist-case-field blacklist-case-field--wide">
        <dt>{ar ? "الدليل" : "Evidence"}</dt>
        <dd>{item.evidence}</dd>
      </div>
      <div className="blacklist-case-field">
        <dt>{ar ? "الصلاحية" : "Validity"}</dt>
        <dd>
          {item.startsAt
            ? formatRiyadhInstant(item.startsAt, locale)
            : ar
              ? "عند التفعيل"
              : "On activation"}
          {item.endsAt ? ` – ${formatRiyadhInstant(item.endsAt, locale)}` : ""}
        </dd>
      </div>
      <div className="blacklist-case-field">
        <dt>{ar ? "الحالة" : "State"}</dt>
        <dd>{statusLabel(item.status, ar)}</dd>
      </div>
      <div className="blacklist-case-field">
        <dt>{ar ? "المراجع" : "Reviewer"}</dt>
        <dd>
          <bdi>{item.reviewerEmail ?? (ar ? "غير معيّن" : "Unassigned")}</bdi>
        </dd>
      </div>
      <div className="blacklist-case-field">
        <dt>{ar ? "أهلية الطلب" : "Ordering eligibility"}</dt>
        <dd>
          {item.restrictsOrdering
            ? ar
              ? "محظور في هذا النطاق"
              : "Blocked in this exact scope"
            : ar
              ? "غير محظور بهذه الحالة"
              : "Not blocked by this case"}
        </dd>
      </div>
    </dl>
  );
}

function ActionButtons({
  ar,
  locale,
  scope,
  item,
  canManage,
  submitting,
  onRunAction,
}: {
  readonly ar: boolean;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly item: BlacklistCase;
  readonly canManage: boolean;
  readonly submitting: boolean;
  readonly onRunAction?: RunBlacklistAction | undefined;
}) {
  if (!canManage) return null;
  return (
    <>
      {allowedActions(item.status)
        .filter((action) => action !== "draft")
        .map((action) => (
          <button
            disabled={submitting || onRunAction === undefined}
            key={action}
            onClick={() => {
              if (onRunAction === undefined) return;
              void confirmAction(ar, locale, scope, item, action, onRunAction);
            }}
            type="button"
          >
            {actionLabel(action, ar)}
          </button>
        ))}
    </>
  );
}

async function confirmAction(
  ar: boolean,
  locale: "ar" | "en",
  scope: CurrentScope,
  item: BlacklistCase,
  action: Exclude<BlacklistAction, "draft">,
  onRunAction: (
    id: string,
    action: Exclude<BlacklistAction, "draft">,
    reason: string,
  ) => Promise<void>,
): Promise<void> {
  await requestConfirmation({
    title: actionLabel(action, ar),
    consequence: consequence(action, ar),
    scope: scopeLabel(scope, item.scopeType, item.scopeId, locale),
    reason: {
      required: true,
      minimumLength: 3,
      label: ar ? "سبب الإجراء" : "Action reason",
    },
    execute: (reason) => onRunAction(item.id, action, reason),
  });
}

async function confirmDraft(
  ar: boolean,
  locale: "ar" | "en",
  scope: CurrentScope,
  input: BlacklistWriteInput,
  onSaveDraft?: (input: BlacklistWriteInput) => Promise<void>,
): Promise<void> {
  if (onSaveDraft === undefined) return;
  await requestConfirmation({
    title: ar ? "حفظ المسودة" : "Save draft",
    consequence: ar
      ? "لن يُحظر الطلب حتى تفعيل الحالة. النطاق المحدد هو نطاق دقيق دون وراثة."
      : "Ordering is not blocked until the case is activated. The selected scope is exact and does not inherit.",
    scope: `${input.scopeType}:${input.scopeId}`,
    reason: {
      required: true,
      minimumLength: 3,
      label: ar ? "سبب المسودة" : "Draft reason",
      initialValue: input.reason,
    },
    execute: async (reason) => {
      await onSaveDraft({ ...input, reason });
    },
  });
  void locale;
  void scope;
}

function actionLabel(
  action: Exclude<BlacklistAction, "draft">,
  ar: boolean,
): string {
  if (action === "activate") return ar ? "تفعيل" : "Activate";
  if (action === "expire") return ar ? "إنهاء الصلاحية" : "Expire";
  return ar ? "استعادة الأهلية" : "Restore";
}

function statusLabel(status: BlacklistStatus, ar: boolean): string {
  const labels: Record<BlacklistStatus, readonly [string, string]> = {
    DRAFT: ["مسودة", "Draft"],
    ACTIVE: ["نشطة", "Active"],
    EXPIRED: ["منتهية", "Expired"],
    LIFTED: ["مرفوعة", "Lifted"],
  };
  return labels[status][ar ? 0 : 1];
}

function reasonCodeLabel(code: BlacklistReasonCode, ar: boolean): string {
  const labels: Record<BlacklistReasonCode, readonly [string, string]> = {
    FRAUD: ["احتيال", "Fraud"],
    ABUSE: ["إساءة استخدام", "Abuse"],
    PAYMENT: ["مشكلة دفع", "Payment"],
    POLICY: ["مخالفة سياسة", "Policy violation"],
    OTHER: ["سبب آخر", "Other"],
  };
  return labels[code][ar ? 0 : 1];
}

function reasonCodeIcon(code: BlacklistReasonCode): string {
  const icons: Record<BlacklistReasonCode, string> = {
    FRAUD: "!",
    ABUSE: "×",
    PAYMENT: "﷼",
    POLICY: "§",
    OTHER: "?",
  };
  return icons[code];
}

function consequence(
  action: Exclude<BlacklistAction, "draft">,
  ar: boolean,
): string {
  if (action === "activate") {
    return ar
      ? "سيُمنع العميل من إنشاء طلبات في هذا النطاق الدقيق فور التفعيل."
      : "The customer will be blocked from placing orders in this exact scope as soon as the case is active.";
  }
  if (action === "expire") {
    return ar
      ? "ستنتهي الحالة ولن تمنع الطلب في هذا النطاق بعد الآن."
      : "The case will expire and will no longer block ordering in this exact scope.";
  }
  return ar
    ? "ستُرفع الحالة وتُعاد أهلية الطلب في هذا النطاق الدقيق."
    : "The case will be lifted and ordering eligibility will be restored for this exact scope.";
}

function selectedScopeDefaults(
  scope: CurrentScope,
  editorCase: BlacklistCase | null,
): { readonly type: BlacklistScopeType; readonly id: string } {
  if (editorCase !== null) {
    return { type: editorCase.scopeType, id: editorCase.scopeId };
  }
  if (scope.kitchen?.id) return { type: Scope.Kitchen, id: scope.kitchen.id };
  if (scope.outlet?.id) return { type: Scope.Outlet, id: scope.outlet.id };
  if (scope.brand?.id) return { type: Scope.Brand, id: scope.brand.id };
  if (scope.legalEntity?.id)
    return { type: Scope.LegalEntity, id: scope.legalEntity.id };
  if (scope.company?.id)
    return { type: Scope.IkalCompany, id: scope.company.id };
  return { type: Scope.IkalCompany, id: "" };
}

interface EditorScopeChoice {
  readonly type: BlacklistScopeType;
  readonly id: string;
  readonly label: string;
}

function editorScopeChoices(
  scope: CurrentScope,
  selected: Readonly<{ type: BlacklistScopeType; id: string }>,
  locale: "ar" | "en",
): readonly EditorScopeChoice[] {
  const candidates = [
    [Scope.IkalCompany, scope.company],
    [Scope.LegalEntity, scope.legalEntity],
    [Scope.Brand, scope.brand],
    [Scope.Outlet, scope.outlet],
    [Scope.Kitchen, scope.kitchen],
    [Scope.Department, scope.department],
    [Scope.SalesChannel, scope.salesChannel],
  ] as const;
  const choices = candidates.flatMap(([type, selection]) =>
    selection?.id
      ? [
          {
            type,
            id: selection.id,
            label: `${scopeLabel(scope, type, selection.id, locale)} — ${operationalValueLabel(type, locale)}`,
          },
        ]
      : [],
  );
  if (!choices.some((choice) => choice.type === selected.type)) {
    choices.unshift({
      type: selected.type,
      id: selected.id,
      label: `${scopeLabel(scope, selected.type, selected.id, locale)} — ${operationalValueLabel(selected.type, locale)}`,
    });
  }
  return choices;
}

function customerOptionPlaceholder(
  ar: boolean,
  state: BlacklistCustomerOptionsState,
): string {
  if (state === "loading")
    return ar ? "جارٍ تحميل العملاء…" : "Loading customers…";
  if (state === "permission-limited")
    return ar ? "قائمة العملاء غير متاحة" : "Customer list unavailable";
  if (state === "empty")
    return ar ? "لا يوجد عملاء في هذا النطاق" : "No customers in this scope";
  if (state === "unavailable")
    return ar ? "تعذر تحميل العملاء" : "Customers could not be loaded";
  return ar ? "اختر اسم العميل" : "Select a customer name";
}

function localDateTimeForRequest(value: string): string | null {
  return value === "" ? null : parseRiyadhLocalDateTime(value);
}

function scopeKey(scope: CurrentScope): string {
  return [
    scope.company?.id,
    scope.legalEntity?.id,
    scope.brand?.id,
    scope.outlet?.id,
    scope.kitchen?.id,
    scope.department?.id,
    scope.salesChannel?.id,
  ].join(":");
}

function stateMessage(kind: BlacklistViewState["kind"], ar: boolean): string {
  const messages = {
    loading: ["جارٍ تحميل الحالات", "Loading restriction cases"],
    empty: ["لا توجد حالات", "No restriction cases exist"],
    "filtered-empty": ["لا توجد حالات مطابقة", "No restriction cases match"],
    "permission-limited": ["الوصول غير متاح", "Access is unavailable"],
    validation: ["تعذر التحقق من الطلب", "The request could not be validated"],
    conflict: ["تغيرت الحالة على الخادم", "The case changed on the server"],
    "rate-limited": [
      "طلبات كثيرة، حاول لاحقًا",
      "Too many requests; try later",
    ],
    "not-found": ["الحالة غير متاحة", "The case is unavailable"],
    "integration-error": [
      "تعذر تحميل الحالات",
      "Restriction cases could not be loaded",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["الوحدة غير متاحة", "The module is unavailable"],
    submitting: ["جارٍ إرسال الطلب", "Submitting request"],
    success: ["حالات التقييد", "Restriction cases"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function isError(kind: BlacklistViewState["kind"]): boolean {
  return [
    "validation",
    "conflict",
    "rate-limited",
    "not-found",
    "integration-error",
    "offline",
    "permission-limited",
  ].includes(kind);
}

function text(value: FormDataEntryValue | null): string {
  return typeof value === "string" ? value.trim() : "";
}

export default BlacklistPage;
