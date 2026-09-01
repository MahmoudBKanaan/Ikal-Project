import type { ReactNode } from "react";
import {
  formatDateOnly,
  formatRiyadhInstant,
} from "@shared/api/adapters/date-time";
import { formatCurrencyAmount } from "@shared/api/adapters/money";
import type { CurrentScope } from "@shared/scope/current-scope";
import { requestTextInput } from "@shared/ui/confirmation-flow";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import type {
  EmployeeAssignmentViewModel,
  EmployeeDetailState,
  EmployeeDocumentViewModel,
  EmployeeSectionState,
} from "./model";

type DetailIcon =
  | "assignment"
  | "attendance"
  | "calendar"
  | "document"
  | "edit"
  | "identity"
  | "lifecycle"
  | "lock"
  | "mail"
  | "payroll"
  | "phone"
  | "request"
  | "shield";

export function EmployeeDetailPage({
  employeeId,
  locale,
  state = { kind: "disabled" },
  canEdit = false,
  canDownloadDocuments = false,
  canRevokeDocuments = false,
  auditAcknowledgement = null,
  revokedDocumentIds = new Set(),
  onDownloadDocument,
  onRevokeDocument,
  onUpdateAssignment,
}: {
  readonly employeeId: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: EmployeeDetailState;
  readonly canEdit?: boolean;
  readonly canDownloadDocuments?: boolean;
  readonly canRevokeDocuments?: boolean;
  readonly auditAcknowledgement?: "download" | "revoke" | null;
  readonly revokedDocumentIds?: ReadonlySet<string>;
  readonly onDownloadDocument?: ((fileId: string) => Promise<void>) | undefined;
  readonly onRevokeDocument?:
    ((documentId: string) => Promise<void>) | undefined;
  readonly onUpdateAssignment?:
    ((assignment: EmployeeAssignmentViewModel) => Promise<void>) | undefined;
}) {
  const ar = locale === "ar";
  return (
    <section
      className="employee-detail-page"
      aria-labelledby="employee-detail-title"
    >
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "الموارد البشرية", "الموظفون", "التفاصيل"]
            : ["Home", "HR", "Employees", "Detail"]
        }
        title={ar ? "تفاصيل الموظف" : "Employee detail"}
      />
      {state.kind === "success" ? (
        <EmployeeWorkspace
          ar={ar}
          locale={locale}
          state={state}
          canEdit={canEdit}
          canDownloadDocuments={canDownloadDocuments}
          canRevokeDocuments={canRevokeDocuments}
          auditAcknowledgement={auditAcknowledgement}
          revokedDocumentIds={revokedDocumentIds}
          onDownloadDocument={onDownloadDocument}
          onRevokeDocument={onRevokeDocument}
          onUpdateAssignment={onUpdateAssignment}
        />
      ) : (
        <EmployeeDetailStatus ar={ar} employeeId={employeeId} state={state} />
      )}
    </section>
  );
}

function EmployeeWorkspace({
  ar,
  locale,
  state,
  canEdit,
  canDownloadDocuments,
  canRevokeDocuments,
  auditAcknowledgement,
  revokedDocumentIds,
  onDownloadDocument,
  onRevokeDocument,
  onUpdateAssignment,
}: {
  readonly ar: boolean;
  readonly locale: "ar" | "en";
  readonly state: Extract<EmployeeDetailState, { kind: "success" }>;
  readonly canEdit: boolean;
  readonly canDownloadDocuments: boolean;
  readonly canRevokeDocuments: boolean;
  readonly auditAcknowledgement: "download" | "revoke" | null;
  readonly revokedDocumentIds: ReadonlySet<string>;
  readonly onDownloadDocument?: ((fileId: string) => Promise<void>) | undefined;
  readonly onRevokeDocument?:
    ((documentId: string) => Promise<void>) | undefined;
  readonly onUpdateAssignment?:
    ((assignment: EmployeeAssignmentViewModel) => Promise<void>) | undefined;
}) {
  const employee = state.employee;
  const displayName = ar ? employee.fullNameAr : employee.fullNameEn;
  const alternateName = ar ? employee.fullNameEn : employee.fullNameAr;
  return (
    <>
      <header className="employee-detail-hero">
        <div className="employee-detail-avatar" aria-hidden="true">
          {initials(displayName)}
        </div>
        <div className="employee-detail-hero__content">
          <p className="employee-detail-eyebrow">
            {ar ? "ملف الموظف" : "Employee profile"}
          </p>
          <h1 id="employee-detail-title">{displayName}</h1>
          <p className="employee-detail-alternate-name">{alternateName}</p>
          <div
            className="employee-detail-chips"
            aria-label={ar ? "ملخص الموظف" : "Employee summary"}
          >
            <StatusPill ar={ar} value={employee.status} />
            <span className="employee-detail-chip">
              <bdi>{employee.employeeNumber}</bdi>
            </span>
            <span className="employee-detail-chip employee-detail-chip--muted">
              <Icon name="calendar" />
              {ar ? "منذ" : "Since"} {formatDateOnly(employee.hireDate, locale)}
            </span>
          </div>
        </div>
        <nav
          className="employee-detail-actions"
          aria-label={ar ? "إجراءات الموظف" : "Employee actions"}
        >
          {canEdit ? (
            <SpaLink
              className="employee-detail-action employee-detail-action--primary"
              href={`/hr/employees/${employee.id}/edit`}
            >
              <Icon name="edit" />
              {ar ? "تعديل الموظف" : "Edit employee"}
            </SpaLink>
          ) : null}
          {state.payroll.kind === "permission-limited" ? null : (
            <SpaLink
              className="employee-detail-action"
              href={`/hr/employees/${employee.id}/salary`}
            >
              <Icon name="payroll" />
              {ar ? "ملف الراتب" : "Salary profile"}
            </SpaLink>
          )}
          {state.lifecycle.kind === "permission-limited" ? null : (
            <SpaLink
              className="employee-detail-action"
              href="/hr/terminations/new"
            >
              <Icon name="lifecycle" />
              {ar ? "إنهاء الخدمة" : "Termination"}
            </SpaLink>
          )}
        </nav>
      </header>

      {auditAcknowledgement === null ? null : (
        <div className="employee-detail-audit-acknowledgement" role="status">
          <span className="employee-detail-section__icon" aria-hidden="true">
            <Icon name="shield" />
          </span>
          <p>
            {auditAcknowledgement === "download"
              ? ar
                ? "تم تفويض التنزيل وفتح الرابط المؤقت. سجّل الخادم حدث التدقيق."
                : "Download authorized and the temporary link opened. The server recorded the audit event."
              : ar
                ? "تم إلغاء الوثيقة وسجّل الخادم حدث التدقيق."
                : "Document revoked. The server recorded the audit event."}
          </p>
        </div>
      )}

      <div className="employee-detail-layout">
        <section className="employee-detail-main">
          <IdentitySection ar={ar} locale={locale} state={state} />
          <div className="employee-detail-section-grid">
            <Section
              ar={ar}
              emptyAr="لا توجد تكليفات مسجلة لهذا الموظف"
              emptyEn="No assignments are recorded for this employee"
              icon="assignment"
              state={state.assignments}
              titleAr="التكليفات"
              titleEn="Assignments"
              render={(assignment) => (
                <AssignmentRow
                  ar={ar}
                  assignment={assignment}
                  locale={locale}
                  onUpdate={onUpdateAssignment}
                />
              )}
            />
            <DocumentSection
              ar={ar}
              locale={locale}
              canDownload={canDownloadDocuments}
              canRevoke={canRevokeDocuments}
              documents={state.documents}
              revokedDocumentIds={revokedDocumentIds}
              onDownload={onDownloadDocument}
              onRevoke={onRevokeDocument}
            />
            <Section
              ar={ar}
              emptyAr="لا توجد سجلات حضور لهذا الموظف"
              emptyEn="No attendance records are available for this employee"
              icon="attendance"
              state={state.attendance}
              titleAr="الحضور"
              titleEn="Attendance"
              render={(attendance) => (
                <div className="employee-detail-record">
                  <div className="employee-detail-record__heading">
                    <strong>
                      <time dateTime={attendance.workDate}>
                        {formatDateOnly(attendance.workDate, locale)}
                      </time>
                    </strong>
                    <StatusPill ar={ar} value={attendance.status} />
                  </div>
                  <dl className="employee-detail-record__meta">
                    <div>
                      <dt>{ar ? "الدخول" : "Check in"}</dt>
                      <dd>
                        {attendance.checkInAt === null
                          ? "—"
                          : formatRiyadhInstant(attendance.checkInAt, locale)}
                      </dd>
                    </div>
                    <div>
                      <dt>{ar ? "الخروج" : "Check out"}</dt>
                      <dd>
                        {attendance.checkOutAt === null
                          ? "—"
                          : formatRiyadhInstant(attendance.checkOutAt, locale)}
                      </dd>
                    </div>
                  </dl>
                  {attendance.exceptions.length === 0 ? null : (
                    <p className="employee-detail-record__note">
                      {attendance.exceptions.map(humanize).join(" · ")}
                    </p>
                  )}
                </div>
              )}
            />
            <Section
              ar={ar}
              emptyAr="لا توجد طلبات موارد بشرية لهذا الموظف"
              emptyEn="No HR requests are recorded for this employee"
              icon="request"
              state={state.hrRequests}
              titleAr="طلبات الموارد البشرية"
              titleEn="HR requests"
              render={(request) => (
                <div className="employee-detail-record">
                  <div className="employee-detail-record__heading">
                    <strong>{request.title}</strong>
                    <StatusPill ar={ar} value={request.status} />
                  </div>
                  <p className="employee-detail-record__note">
                    <bdi>
                      {ar
                        ? operationalValueLabel(request.type, ar)
                        : humanize(request.type)}
                    </bdi>{" "}
                    ·{" "}
                    <time dateTime={request.createdAt}>
                      {formatRiyadhInstant(request.createdAt, locale)}
                    </time>
                  </p>
                </div>
              )}
            />
            <Section
              ar={ar}
              emptyAr="لا يوجد ملف راتب لهذا الموظف"
              emptyEn="No salary profile is recorded for this employee"
              icon="payroll"
              state={state.payroll}
              titleAr="ملخص الراتب"
              titleEn="Payroll summary"
              render={(payroll) => (
                <div className="employee-detail-record employee-detail-record--payroll">
                  <div className="employee-detail-record__heading">
                    <strong>
                      {formatCurrencyAmount(
                        payroll.baseSalary,
                        payroll.currency,
                        locale,
                      )}
                    </strong>
                    <StatusPill ar={ar} value={payroll.status} />
                  </div>
                  <dl className="employee-detail-record__meta">
                    <div>
                      <dt>{ar ? "البدلات" : "Allowances"}</dt>
                      <dd>
                        {formatCurrencyAmount(
                          payroll.allowances,
                          payroll.currency,
                          locale,
                        )}
                      </dd>
                    </div>
                    <div>
                      <dt>{ar ? "الخصومات" : "Deductions"}</dt>
                      <dd>
                        {formatCurrencyAmount(
                          payroll.deductions,
                          payroll.currency,
                          locale,
                        )}
                      </dd>
                    </div>
                  </dl>
                  <p className="employee-detail-record__note">
                    {ar ? "يسري من" : "Effective from"}{" "}
                    {formatDateOnly(payroll.effectiveFrom, locale)}
                  </p>
                </div>
              )}
            />
            <Section
              ar={ar}
              emptyAr="لا توجد حالات دورة حياة لهذا الموظف"
              emptyEn="No lifecycle cases are recorded for this employee"
              icon="lifecycle"
              state={state.lifecycle}
              titleAr="دورة حياة الموظف"
              titleEn="Lifecycle"
              render={(lifecycle) => (
                <div className="employee-detail-record">
                  <div className="employee-detail-record__heading">
                    <strong>
                      {ar
                        ? operationalValueLabel(lifecycle.kind, ar)
                        : humanize(lifecycle.kind)}
                    </strong>
                    <StatusPill ar={ar} value={lifecycle.status} />
                  </div>
                  {lifecycle.effectiveAt === null ? null : (
                    <p className="employee-detail-record__note">
                      <time dateTime={lifecycle.effectiveAt}>
                        {formatRiyadhInstant(lifecycle.effectiveAt, locale)}
                      </time>
                    </p>
                  )}
                </div>
              )}
            />
          </div>
        </section>
        <aside
          className="employee-detail-contract"
          aria-label={ar ? "حالة الخصوصية" : "Privacy status"}
        >
          <span className="employee-detail-contract__icon" aria-hidden="true">
            <Icon name="shield" />
          </span>
          <p className="employee-detail-eyebrow">
            {ar ? "حماية البيانات" : "Data protection"}
          </p>
          <h2>{ar ? "وصول حساس ومدقق" : "Sensitive audited access"}</h2>
          <p>
            {ar
              ? "يتم إظهار كل قسم حسب صلاحياتك. روابط الوثائق مؤقتة، وتُسجل عمليات القراءة والتنزيل والإلغاء في سجل التدقيق."
              : "Each section is shown according to your permissions. Document links are temporary, and reads, downloads, and revocations are audit logged."}
          </p>
          <div className="employee-detail-contract__assurance">
            <Icon name="lock" />
            <span>
              {ar
                ? "لا يتم تخزين الروابط الموقعة"
                : "Signed links are never stored"}
            </span>
          </div>
        </aside>
      </div>
    </>
  );
}

function EmployeeDetailStatus({
  ar,
  employeeId,
  state,
}: {
  readonly ar: boolean;
  readonly employeeId: string;
  readonly state: Exclude<EmployeeDetailState, { kind: "success" }>;
}) {
  const error = isErrorState(state.kind);
  return (
    <>
      <header className="employee-detail-page-header">
        <div>
          <p className="employee-detail-eyebrow">
            {ar ? "الموارد البشرية" : "Human resources"}
          </p>
          <h1 id="employee-detail-title">
            {ar ? "تفاصيل الموظف" : "Employee detail"}
          </h1>
        </div>
        <bdi className="employee-detail-id">{employeeId}</bdi>
      </header>
      <section
        className={`employee-detail-state${error ? " employee-detail-state--error" : ""}`}
        aria-busy={state.kind === "loading" || state.kind === "submitting"}
        role={error ? "alert" : "status"}
      >
        <span className="employee-detail-state__icon" aria-hidden="true">
          <Icon name={error ? "lock" : "identity"} />
        </span>
        <h2>{message(state.kind, ar)}</h2>
        {state.kind === "disabled" ? (
          <p>
            {ar
              ? "لا يتم تحميل بيانات الموظف الحساسة حتى اكتمال عقد الجلسة وتفعيل الوحدة."
              : "Sensitive employee data is not loaded until the session contract and module activation are complete."}
          </p>
        ) : null}
      </section>
    </>
  );
}

function IdentitySection({
  ar,
  locale,
  state,
}: {
  readonly ar: boolean;
  readonly locale: "ar" | "en";
  readonly state: Extract<EmployeeDetailState, { kind: "success" }>;
}) {
  const employee = state.employee;
  return (
    <section
      className="employee-detail-identity"
      aria-labelledby="employee-identity-title"
    >
      <SectionHeading
        ar={ar}
        count={null}
        icon="identity"
        titleAr="البيانات الأساسية"
        titleEn="Essential information"
      />
      <h2 className="sr-only" id="employee-identity-title">
        {ar ? "البيانات الأساسية" : "Essential information"}
      </h2>
      <dl className="employee-detail-fields">
        <DetailField
          icon="identity"
          label={ar ? "الاسم بالعربية" : "Arabic name"}
          value={<span lang="ar">{employee.fullNameAr}</span>}
        />
        <DetailField
          icon="identity"
          label={ar ? "الاسم بالإنجليزية" : "English name"}
          value={<span lang="en">{employee.fullNameEn}</span>}
        />
        <DetailField
          icon="phone"
          label={ar ? "رقم الهاتف" : "Phone number"}
          value={<bdi>{employee.maskedPhone}</bdi>}
        />
        <DetailField
          icon="mail"
          label={ar ? "البريد الإلكتروني" : "Email address"}
          value={
            <bdi>
              {employee.maskedEmail ?? (ar ? "غير متوفر" : "Not provided")}
            </bdi>
          }
        />
        <DetailField
          icon="calendar"
          label={ar ? "تاريخ التعيين" : "Hire date"}
          value={
            <time dateTime={employee.hireDate}>
              {formatDateOnly(employee.hireDate, locale)}
            </time>
          }
        />
        <DetailField
          icon="identity"
          label={ar ? "الرقم الوظيفي" : "Employee number"}
          value={<bdi>{employee.employeeNumber}</bdi>}
        />
        <DetailField
          icon="assignment"
          label={ar ? "الكيان القانوني" : "Legal entity"}
          value={
            <bdi className="employee-detail-code">
              {employee.legalEntityId ?? "—"}
            </bdi>
          }
        />
        <DetailField
          icon="assignment"
          label={ar ? "العلامة التجارية" : "Brand"}
          value={
            <bdi className="employee-detail-code">
              {employee.brandId ?? "—"}
            </bdi>
          }
        />
      </dl>
    </section>
  );
}

function DetailField({
  icon,
  label,
  value,
}: {
  readonly icon: DetailIcon;
  readonly label: string;
  readonly value: ReactNode;
}) {
  return (
    <div>
      <span className="employee-detail-field__icon" aria-hidden="true">
        <Icon name={icon} />
      </span>
      <dt>{label}</dt>
      <dd>{value}</dd>
    </div>
  );
}

function Section<T>({
  ar,
  state,
  titleAr,
  titleEn,
  emptyAr,
  emptyEn,
  icon,
  render,
}: {
  readonly ar: boolean;
  readonly state: EmployeeSectionState<T>;
  readonly titleAr: string;
  readonly titleEn: string;
  readonly emptyAr: string;
  readonly emptyEn: string;
  readonly icon: DetailIcon;
  readonly render: (item: T) => ReactNode;
}) {
  if (state.kind === "permission-limited") return null;
  const count = state.kind === "success" ? state.items.length : null;
  return (
    <section className="employee-detail-section">
      <SectionHeading
        ar={ar}
        count={count}
        icon={icon}
        titleAr={titleAr}
        titleEn={titleEn}
      />
      {state.kind !== "success" ? (
        <div
          className="employee-detail-section__message employee-detail-section__message--error"
          role="alert"
        >
          <Icon name="lock" />
          <p>{employeeSectionFailureMessage(state.kind, ar)}</p>
        </div>
      ) : state.items.length === 0 ? (
        <div className="employee-detail-section__message">
          <span aria-hidden="true">
            <Icon name={icon} />
          </span>
          <p>{ar ? emptyAr : emptyEn}</p>
        </div>
      ) : (
        <ul className="employee-detail-records">
          {state.items.map((item, index) => (
            <li key={itemKey(item, index)}>{render(item)}</li>
          ))}
        </ul>
      )}
    </section>
  );
}

function SectionHeading({
  ar,
  count,
  icon,
  titleAr,
  titleEn,
}: {
  readonly ar: boolean;
  readonly count: number | null;
  readonly icon: DetailIcon;
  readonly titleAr: string;
  readonly titleEn: string;
}) {
  return (
    <header className="employee-detail-section__header">
      <span className="employee-detail-section__icon" aria-hidden="true">
        <Icon name={icon} />
      </span>
      <div>
        <h3>{ar ? titleAr : titleEn}</h3>
        {count === null ? null : (
          <p>
            {ar
              ? `${String(count)} سجل`
              : `${String(count)} ${count === 1 ? "record" : "records"}`}
          </p>
        )}
      </div>
    </header>
  );
}

function employeeSectionFailureMessage(
  kind: Exclude<
    EmployeeSectionState<unknown>["kind"],
    "success" | "permission-limited"
  >,
  ar: boolean,
): string {
  const messages = {
    validation: [
      "تعذر قراءة بيانات هذا القسم",
      "This section returned data in an unexpected format",
    ],
    conflict: ["تعارضت بيانات هذا القسم", "This section's data is in conflict"],
    "rate-limited": [
      "طلبات كثيرة جدًا. حاول مرة أخرى بعد قليل",
      "Too many requests. Try again shortly",
    ],
    "integration-error": [
      "تعذر تحميل هذا القسم حاليًا",
      "This section could not be loaded right now",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function AssignmentRow({
  ar,
  assignment,
  locale,
  onUpdate,
}: {
  readonly ar: boolean;
  readonly assignment: EmployeeAssignmentViewModel;
  readonly locale: "ar" | "en";
  readonly onUpdate?:
    ((assignment: EmployeeAssignmentViewModel) => Promise<void>) | undefined;
}) {
  return (
    <div className="employee-detail-record">
      <div className="employee-detail-record__heading">
        <strong>
          {ar ? assignment.positionTitleAr : assignment.positionTitleEn}
        </strong>
        <StatusPill ar={ar} value={assignment.status} />
      </div>
      <p className="employee-detail-record__note">
        {formatDateOnly(assignment.startDate, locale)}
        {assignment.endDate === null
          ? ` · ${ar ? "حالي" : "Current"}`
          : ` – ${formatDateOnly(assignment.endDate, locale)}`}
      </p>
      {onUpdate === undefined ? null : (
        <button
          className="employee-detail-record__action"
          type="button"
          onClick={() => {
            void (async () => {
              const title = await requestTextInput(
                ar ? "المسمى الوظيفي بالإنجليزية" : "English position title",
                assignment.positionTitleEn,
              );
              if (title === null || title.trim() === "") return;
              await onUpdate({ ...assignment, positionTitleEn: title.trim() });
            })();
          }}
        >
          <Icon name="edit" />
          {ar ? "تحديث المسمى" : "Update title"}
        </button>
      )}
    </div>
  );
}

function DocumentSection({
  ar,
  locale,
  documents,
  canDownload,
  canRevoke,
  revokedDocumentIds,
  onDownload,
  onRevoke,
}: {
  readonly ar: boolean;
  readonly locale: "ar" | "en";
  readonly documents: EmployeeSectionState<EmployeeDocumentViewModel>;
  readonly canDownload: boolean;
  readonly canRevoke: boolean;
  readonly revokedDocumentIds: ReadonlySet<string>;
  readonly onDownload?: ((fileId: string) => Promise<void>) | undefined;
  readonly onRevoke?: ((documentId: string) => Promise<void>) | undefined;
}) {
  return (
    <Section
      ar={ar}
      emptyAr="لا توجد وثائق مسجلة لهذا الموظف"
      emptyEn="No documents are recorded for this employee"
      icon="document"
      state={documents}
      titleAr="الوثائق"
      titleEn="Documents"
      render={(document) => {
        const revoked =
          document.status === "REVOKED" || revokedDocumentIds.has(document.id);
        return (
          <div className="employee-detail-record">
            <div className="employee-detail-record__heading">
              <strong>
                {ar
                  ? operationalValueLabel(document.type, ar)
                  : humanize(document.type)}
              </strong>
              <StatusPill
                ar={ar}
                value={revoked ? "REVOKED" : document.status}
              />
            </div>
            {document.expiresAt === null ? null : (
              <p className="employee-detail-record__note">
                {ar ? "ينتهي" : "Expires"}{" "}
                <time dateTime={document.expiresAt}>
                  {formatDateOnly(document.expiresAt, locale)}
                </time>
              </p>
            )}
            <div className="employee-detail-record__actions">
              {canDownload && !revoked && onDownload !== undefined ? (
                <button
                  className="employee-detail-record__action"
                  type="button"
                  onClick={() => {
                    void onDownload(document.fileId);
                  }}
                >
                  <Icon name="document" />
                  {ar ? "تنزيل آمن" : "Secure download"}
                </button>
              ) : null}
              {canRevoke && !revoked && onRevoke !== undefined ? (
                <button
                  className="employee-detail-record__action employee-detail-record__action--danger"
                  type="button"
                  onClick={() => {
                    void onRevoke(document.id);
                  }}
                >
                  <Icon name="lock" />
                  {ar ? "إلغاء الوثيقة" : "Revoke document"}
                </button>
              ) : null}
            </div>
          </div>
        );
      }}
    />
  );
}

function StatusPill({
  ar,
  value,
}: {
  readonly ar: boolean;
  readonly value: string;
}) {
  const tone = ["ACTIVE", "APPROVED", "CLOSED", "EXECUTED"].includes(value)
    ? "positive"
    : ["REVOKED", "REJECTED", "TERMINATED", "CANCELLED", "EXPIRED"].includes(
          value,
        )
      ? "negative"
      : ["PENDING", "OPEN", "ON_LEAVE", "IN_PROGRESS", "FUTURE"].includes(value)
        ? "warning"
        : "neutral";
  return (
    <span className={`employee-detail-status employee-detail-status--${tone}`}>
      <bdi>{ar ? operationalValueLabel(value, ar) : humanize(value)}</bdi>
    </span>
  );
}

function message(kind: EmployeeDetailState["kind"], ar: boolean) {
  const messages = {
    loading: ["جارٍ تحميل الموظف", "Loading employee"],
    "permission-limited": ["الوصول غير متاح", "Employee access is unavailable"],
    validation: ["تعذر التحقق من الموظف", "Employee validation failed"],
    conflict: ["تغيرت البيانات على الخادم", "Employee changed on the server"],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": [
      "خدمة الموارد البشرية غير متاحة",
      "HR service is unavailable",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["تفاصيل الموظف غير متاحة", "Employee Detail is unavailable"],
    submitting: ["جارٍ تحديث الموظف", "Updating employee"],
    "not-found": ["الصفحة غير متاحة", "Page unavailable"],
    success: ["بيانات الموظف", "Employee information"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function isErrorState(kind: EmployeeDetailState["kind"]) {
  return [
    "validation",
    "conflict",
    "rate-limited",
    "integration-error",
    "offline",
    "not-found",
  ].includes(kind);
}
function itemKey(item: unknown, index: number): string {
  if (typeof item === "object" && item !== null && "id" in item) {
    const id = (item as { readonly id?: unknown }).id;
    if (typeof id === "string") return id;
  }
  return String(index);
}
function initials(value: string): string {
  const parts = value.trim().split(/\s+/u).filter(Boolean);
  return (
    parts
      .slice(0, 2)
      .map((part) => part[0] ?? "")
      .join("")
      .toUpperCase() || "E"
  );
}
function humanize(value: string): string {
  return value
    .toLowerCase()
    .split("_")
    .filter(Boolean)
    .map((word) => `${word[0]?.toUpperCase() ?? ""}${word.slice(1)}`)
    .join(" ");
}

function Icon({ name }: { readonly name: DetailIcon }) {
  const paths: Record<DetailIcon, ReactNode> = {
    assignment: (
      <>
        <path d="M9 6h6" />
        <path d="M10 3h4a2 2 0 0 1 2 2v1h3v14H5V6h3V5a2 2 0 0 1 2-2Z" />
        <path d="M5 11h14" />
      </>
    ),
    attendance: (
      <>
        <circle cx="12" cy="12" r="9" />
        <path d="M12 7v5l3 2" />
      </>
    ),
    calendar: (
      <>
        <rect x="3" y="5" width="18" height="16" rx="3" />
        <path d="M8 3v4M16 3v4M3 10h18" />
      </>
    ),
    document: (
      <>
        <path d="M6 3h8l4 4v14H6z" />
        <path d="M14 3v5h5M9 13h6M9 17h6" />
      </>
    ),
    edit: (
      <>
        <path d="m4 20 4.3-1 10.2-10.2a2.1 2.1 0 0 0-3-3L5.3 16Z" />
        <path d="m13.8 7.5 3 3" />
      </>
    ),
    identity: (
      <>
        <circle cx="12" cy="8" r="4" />
        <path d="M4.5 21a7.5 7.5 0 0 1 15 0" />
      </>
    ),
    lifecycle: (
      <>
        <path d="M20 7h-6V1" />
        <path d="M20 7a9 9 0 1 0 1 8" />
      </>
    ),
    lock: (
      <>
        <rect x="5" y="10" width="14" height="11" rx="2" />
        <path d="M8 10V7a4 4 0 0 1 8 0v3" />
      </>
    ),
    mail: (
      <>
        <rect x="3" y="5" width="18" height="14" rx="2" />
        <path d="m4 7 8 6 8-6" />
      </>
    ),
    payroll: (
      <>
        <rect x="3" y="5" width="18" height="14" rx="3" />
        <path d="M7 10h6M7 14h4M17 10v4" />
      </>
    ),
    phone: (
      <path d="M7 3h3l1.5 4-2 1.5a14 14 0 0 0 6 6l1.5-2 4 1.5v3c0 2-1.7 4-4 4C9.3 21 3 14.7 3 7c0-2.3 2-4 4-4Z" />
    ),
    request: (
      <>
        <path d="M5 4h14v16H5z" />
        <path d="M8 8h8M8 12h8M8 16h5" />
      </>
    ),
    shield: (
      <>
        <path d="M12 2 20 6v6c0 5-3.5 8.5-8 10-4.5-1.5-8-5-8-10V6Z" />
        <path d="m8.5 12 2.3 2.3 4.7-5" />
      </>
    ),
  };
  return (
    <svg
      className="employee-detail-icon"
      viewBox="0 0 24 24"
      aria-hidden="true"
      focusable="false"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.8"
      strokeLinecap="round"
      strokeLinejoin="round"
    >
      {paths[name]}
    </svg>
  );
}

export default EmployeeDetailPage;
