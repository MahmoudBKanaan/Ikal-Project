import type { SyntheticEvent } from "react";
import { requestConfirmation } from "@shared/ui/confirmation-flow";
import type { CurrentScope } from "@shared/scope/current-scope";
import { Scope } from "@shared/scope/scope-catalogue";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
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

export function BlacklistPage({
  locale,
  scope,
  view,
  state,
  selected = null,
  canManage = false,
  submitting = false,
  editorCase = null,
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
  readonly onFilterStatus?: FilterBlacklistStatus | undefined;
  readonly statusFilter?: BlacklistStatus | null;
  readonly onRunAction?: RunBlacklistAction | undefined;
  readonly onSaveDraft?: SaveBlacklistDraft | undefined;
}) {
  const ar = locale === "ar";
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
      <h1 id="blacklist-title">
        {ar ? "حالات تقييد العملاء" : "Customer restriction cases"}
      </h1>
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
          editorCase={editorCase}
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
    <>
      <p role={isError(state.kind) ? "alert" : "status"}>
        {stateMessage(state.kind, ar)}
      </p>
      {canManage ? (
        <p>
          <SpaLink href="/customers/blacklist/new">
            {ar ? "إنشاء مسودة حالة" : "Create draft case"}
          </SpaLink>
        </p>
      ) : null}
      <label className="md-select-control">
        <span className="visually-hidden">{ar ? "الحالة" : "Status"}</span>
        <select
          aria-label={ar ? "الحالة" : "Status"}
          onChange={(event) =>
            onFilterStatus?.(
              event.currentTarget.value === ""
                ? null
                : (event.currentTarget.value as BlacklistStatus),
            )
          }
          value={statusFilter ?? ""}
        >
          <option value="">{ar ? "الحالة: الكل" : "Status: All"}</option>
          <option value="DRAFT">{ar ? "مسودة" : "Draft"}</option>
          <option value="ACTIVE">{ar ? "نشطة" : "Active"}</option>
          <option value="EXPIRED">{ar ? "منتهية" : "Expired"}</option>
          <option value="LIFTED">{ar ? "مرفوعة" : "Restored"}</option>
        </select>
      </label>
      {cases.length > 0 ? (
        <ul>
          {cases.map((item) => (
            <li key={item.id}>
              <article>
                <h2>
                  <SpaLink href={`/customers/blacklist/${item.id}`}>
                    {item.reasonCode} — {item.status}
                  </SpaLink>
                </h2>
                <CaseFields ar={ar} item={item} locale={locale} scope={scope} />
                <ActionButtons
                  ar={ar}
                  canManage={canManage}
                  item={item}
                  locale={locale}
                  onRunAction={onRunAction}
                  scope={scope}
                  submitting={submitting}
                />
              </article>
            </li>
          ))}
        </ul>
      ) : null}
    </>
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
    <article>
      {canManage && selected.status === "DRAFT" ? (
        <p>
          <SpaLink href={`/customers/blacklist/${selected.id}/edit`}>
            {ar ? "تعديل المسودة" : "Edit draft"}
          </SpaLink>
        </p>
      ) : null}
      <h2>{selected.reasonCode}</h2>
      <CaseFields ar={ar} item={selected} locale={locale} scope={scope} />
      <ActionButtons
        ar={ar}
        canManage={canManage}
        item={selected}
        locale={locale}
        onRunAction={onRunAction}
        scope={scope}
        submitting={submitting}
      />
    </article>
  );
}

function EditorView({
  ar,
  locale,
  scope,
  editorCase,
  submitting,
  onSaveDraft,
}: {
  readonly ar: boolean;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly editorCase: BlacklistCase | null;
  readonly submitting: boolean;
  readonly onSaveDraft?: SaveBlacklistDraft | undefined;
}) {
  const selected = selectedScopeDefaults(scope, editorCase);
  return (
    <form
      className="blacklist-case-editor"
      onSubmit={(event: SyntheticEvent<HTMLFormElement>) => {
        event.preventDefault();
        const data = new FormData(event.currentTarget);
        const input: BlacklistWriteInput = {
          customerId: text(data.get("customerId")),
          scopeType: text(data.get("scopeType")) as BlacklistScopeType,
          scopeId: text(data.get("scopeId")),
          reasonCode: text(data.get("reasonCode")) as BlacklistReasonCode,
          reason: text(data.get("reason")),
          evidence: text(data.get("evidence")),
          startsAt: emptyToNull(text(data.get("startsAt"))),
          endsAt: emptyToNull(text(data.get("endsAt"))),
        };
        if (
          input.customerId === "" ||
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
            <div className="blacklist-editor-grid blacklist-editor-grid--three">
              <label className="blacklist-editor-field">
                <span>{ar ? "معرّف العميل" : "Customer ID"}</span>
                <input
                  aria-label={ar ? "معرّف العميل" : "Customer ID"}
                  autoComplete="off"
                  defaultValue={editorCase?.customerId ?? ""}
                  name="customerId"
                  required
                />
                <small>
                  {ar
                    ? "المعرّف الفريد لحساب العميل"
                    : "The customer's unique account identifier"}
                </small>
              </label>
              <label className="blacklist-editor-field">
                <span>{ar ? "نوع النطاق" : "Scope type"}</span>
                <select
                  aria-label={ar ? "نوع النطاق" : "Scope type"}
                  defaultValue={selected.type}
                  name="scopeType"
                  required
                >
                  <option value={Scope.IkalCompany}>{Scope.IkalCompany}</option>
                  <option value={Scope.LegalEntity}>{Scope.LegalEntity}</option>
                  <option value={Scope.Brand}>{Scope.Brand}</option>
                  <option value={Scope.Outlet}>{Scope.Outlet}</option>
                  <option value={Scope.Kitchen}>{Scope.Kitchen}</option>
                  <option value={Scope.SalesChannel}>
                    {Scope.SalesChannel}
                  </option>
                </select>
                <small>
                  {ar ? "مستوى تطبيق التقييد" : "Restriction application level"}
                </small>
              </label>
              <label className="blacklist-editor-field">
                <span>{ar ? "معرّف النطاق" : "Scope ID"}</span>
                <input
                  aria-label={ar ? "معرّف النطاق" : "Scope ID"}
                  defaultValue={selected.id}
                  name="scopeId"
                  required
                />
                <small>
                  {ar ? "النطاق المحدد المتأثر" : "The specific affected scope"}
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
              <label className="blacklist-editor-field">
                <span>{ar ? "سبب التصنيف" : "Reason code"}</span>
                <select
                  aria-label={ar ? "سبب التصنيف" : "Reason code"}
                  defaultValue={editorCase?.reasonCode ?? "FRAUD"}
                  name="reasonCode"
                  required
                >
                  <option value="FRAUD">FRAUD</option>
                  <option value="ABUSE">ABUSE</option>
                  <option value="PAYMENT">PAYMENT</option>
                  <option value="POLICY">POLICY</option>
                  <option value="OTHER">OTHER</option>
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
                  defaultValue={editorCase?.startsAt ?? ""}
                  name="startsAt"
                  placeholder="YYYY-MM-DDTHH:mm:ssZ"
                  type="text"
                />
                <small>{ar ? "اختياري — بتوقيت UTC" : "Optional — UTC"}</small>
              </label>
              <label className="blacklist-editor-field">
                <span>{ar ? "ينتهي" : "Ends"}</span>
                <input
                  aria-label={ar ? "ينتهي" : "Ends"}
                  defaultValue={editorCase?.endsAt ?? ""}
                  name="endsAt"
                  placeholder="YYYY-MM-DDTHH:mm:ssZ"
                  type="text"
                />
                <small>{ar ? "اختياري — بتوقيت UTC" : "Optional — UTC"}</small>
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
    <dl>
      <div>
        <dt>{ar ? "النطاق" : "Scope"}</dt>
        <dd>
          <bdi>
            {item.scopeType} —{" "}
            {scopeLabel(scope, item.scopeType, item.scopeId, locale)}
          </bdi>
        </dd>
      </div>
      <div>
        <dt>{ar ? "السبب" : "Reason"}</dt>
        <dd>{item.reason}</dd>
      </div>
      <div>
        <dt>{ar ? "الدليل" : "Evidence"}</dt>
        <dd>{item.evidence}</dd>
      </div>
      <div>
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
      <div>
        <dt>{ar ? "الحالة" : "State"}</dt>
        <dd>{item.status}</dd>
      </div>
      <div>
        <dt>{ar ? "المراجع" : "Reviewer"}</dt>
        <dd>
          <bdi>{item.reviewerId ?? (ar ? "غير معيّن" : "Unassigned")}</bdi>
        </dd>
      </div>
      <div>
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
  if (scope.brand?.id) return { type: Scope.Brand, id: scope.brand.id };
  if (scope.company?.id)
    return { type: Scope.IkalCompany, id: scope.company.id };
  return { type: Scope.IkalCompany, id: "" };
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

function emptyToNull(value: string): string | null {
  return value === "" ? null : value;
}

export default BlacklistPage;
