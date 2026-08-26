import type { ReactNode } from "react";
import {
  formatDateOnly,
  formatRiyadhInstant,
} from "@shared/api/adapters/date-time";
import type { CurrentScope } from "@shared/scope/current-scope";
import { requestTextInput } from "@shared/ui/confirmation-flow";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import type {
  EmployeeAssignmentViewModel,
  EmployeeDetailState,
  EmployeeDocumentViewModel,
  EmployeeSectionState,
} from "./model";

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
  readonly onDownloadDocument?: (fileId: string) => Promise<void>;
  readonly onRevokeDocument?: (documentId: string) => Promise<void>;
  readonly onUpdateAssignment?: (
    assignment: EmployeeAssignmentViewModel,
  ) => Promise<void>;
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
      <h1 id="employee-detail-title">
        {ar ? "تفاصيل الموظف" : "Employee detail"}
      </h1>
      <bdi className="employee-detail-id">{employeeId}</bdi>
      {auditAcknowledgement === null ? null : (
        <p className="employee-detail-audit-acknowledgement" role="status">
          {auditAcknowledgement === "download"
            ? ar
              ? "تم تفويض التنزيل وفتح الرابط المؤقت. سجّل الخادم حدث التدقيق."
              : "Download authorized and the temporary link opened. The server recorded the audit event."
            : ar
              ? "تم إلغاء الوثيقة وسجّل الخادم حدث التدقيق."
              : "Document revoked. The server recorded the audit event."}
        </p>
      )}
      <div className="employee-detail-layout">
        <section
          className="employee-detail-state"
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          role={isErrorState(state.kind) ? "alert" : "status"}
        >
          <h2>{message(state.kind, ar)}</h2>
          {state.kind === "success" ? (
            <>
              <IdentitySection ar={ar} locale={locale} state={state} />
              <p className="employee-detail-actions">
                {canEdit ? (
                  <SpaLink href={`/hr/employees/${employeeId}/edit`}>
                    {ar ? "تعديل الموظف" : "Edit employee"}
                  </SpaLink>
                ) : null}{" "}
                {state.payroll.kind === "permission-limited" ? null : (
                  <SpaLink href={`/hr/employees/${employeeId}/salary`}>
                    {ar ? "ملف الراتب" : "Salary profile"}
                  </SpaLink>
                )}{" "}
                {state.lifecycle.kind === "permission-limited" ? null : (
                  <SpaLink href="/hr/terminations/new">
                    {ar ? "إنهاء الخدمة" : "Termination"}
                  </SpaLink>
                )}
              </p>
              <Section
                ar={ar}
                emptyAr="لا توجد تكليفات"
                emptyEn="No assignments"
                state={state.assignments}
                titleAr="التكليفات"
                titleEn="Assignments"
                render={(assignment) => (
                  <AssignmentRow
                    ar={ar}
                    assignment={assignment}
                    onUpdate={onUpdateAssignment}
                  />
                )}
              />
              <DocumentSection
                ar={ar}
                canDownload={canDownloadDocuments}
                canRevoke={canRevokeDocuments}
                documents={state.documents}
                revokedDocumentIds={revokedDocumentIds}
                onDownload={onDownloadDocument}
                onRevoke={onRevokeDocument}
              />
              <Section
                ar={ar}
                emptyAr="لا توجد سجلات حضور"
                emptyEn="No attendance records"
                state={state.attendance}
                titleAr="الحضور"
                titleEn="Attendance"
                render={(attendance) => (
                  <>
                    <bdi>{ar ? attendance.labelAr : attendance.labelEn}</bdi>
                    {" — "}
                    <bdi>{attendance.status}</bdi>
                    {attendance.occurredAt === null ? null : (
                      <time dateTime={attendance.occurredAt}>
                        {" · "}
                        {formatRiyadhInstant(attendance.occurredAt, locale)}
                      </time>
                    )}
                  </>
                )}
              />
              <Section
                ar={ar}
                emptyAr="لا توجد طلبات"
                emptyEn="No HR requests"
                state={state.hrRequests}
                titleAr="طلبات الموارد البشرية"
                titleEn="HR requests"
                render={(request) => (
                  <>
                    <bdi>{request.type}</bdi> — {request.title} —{" "}
                    <bdi>{request.status}</bdi>
                  </>
                )}
              />
              <Section
                ar={ar}
                emptyAr="لا يوجد ملخص راتب"
                emptyEn="No payroll summary"
                state={state.payroll}
                titleAr="ملخص الرواتب"
                titleEn="Payroll summary"
                render={(payroll) => (
                  <>
                    <bdi>{payroll.status}</bdi> — {payroll.currency}{" "}
                    <bdi>{payroll.baseSalary}</bdi> +{" "}
                    <bdi>{payroll.allowances}</bdi> −{" "}
                    <bdi>{payroll.deductions}</bdi>
                  </>
                )}
              />
              <Section
                ar={ar}
                emptyAr="لا توجد حالات دورة حياة"
                emptyEn="No lifecycle cases"
                state={state.lifecycle}
                titleAr="دورة حياة الموظف"
                titleEn="Lifecycle"
                render={(lifecycle) => (
                  <>
                    <bdi>{lifecycle.kind}</bdi> — <bdi>{lifecycle.status}</bdi>
                    {lifecycle.effectiveAt === null ? null : (
                      <time dateTime={lifecycle.effectiveAt}>
                        {" · "}
                        {formatRiyadhInstant(lifecycle.effectiveAt, locale)}
                      </time>
                    )}
                  </>
                )}
              />
            </>
          ) : state.kind === "disabled" ? (
            <p>
              {ar
                ? "لا يتم تحميل بيانات الموظف الحساسة حتى اكتمال عقد الجلسة وتفعيل الوحدة."
                : "Sensitive employee data is not loaded until the session contract and module activation are complete."}
            </p>
          ) : null}
        </section>
        <aside
          className="employee-detail-contract"
          aria-label={ar ? "حالة الخصوصية" : "Privacy status"}
        >
          <h2>{ar ? "وصول حساس ومدقق" : "Sensitive audited access"}</h2>
          <p>
            {ar
              ? "كل قسم يتطلب إذنه المستقل. الروابط الموقعة مؤقتة ولا تُخزّن."
              : "Each section requires its independent permission. Signed links are temporary and never stored."}
          </p>
        </aside>
      </div>
    </section>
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
    <section aria-labelledby="employee-identity-title">
      <h3 id="employee-identity-title">{ar ? "الهوية" : "Identity"}</h3>
      <dl className="employee-detail-fields">
        <div>
          <dt>{ar ? "الاسم بالعربية" : "Arabic name"}</dt>
          <dd lang="ar">{employee.fullNameAr}</dd>
        </div>
        <div>
          <dt>{ar ? "الاسم بالإنجليزية" : "English name"}</dt>
          <dd lang="en">{employee.fullNameEn}</dd>
        </div>
        <div>
          <dt>{ar ? "الرقم الوظيفي" : "Employee number"}</dt>
          <dd>
            <bdi>{employee.employeeNumber}</bdi>
          </dd>
        </div>
        <div>
          <dt>{ar ? "الهاتف" : "Phone"}</dt>
          <dd>
            <bdi>{employee.maskedPhone}</bdi>
          </dd>
        </div>
        <div>
          <dt>{ar ? "البريد الإلكتروني" : "Email"}</dt>
          <dd>
            <bdi>
              {employee.maskedEmail ?? (ar ? "غير متوفر" : "Not provided")}
            </bdi>
          </dd>
        </div>
        <div>
          <dt>{ar ? "الحالة" : "Status"}</dt>
          <dd>
            <bdi>{employee.status}</bdi>
          </dd>
        </div>
        <div>
          <dt>{ar ? "تاريخ التعيين" : "Hire date"}</dt>
          <dd>
            <time dateTime={employee.hireDate}>
              {formatDateOnly(employee.hireDate, locale)}
            </time>
          </dd>
        </div>
        <div>
          <dt>{ar ? "الكيان القانوني" : "Legal entity"}</dt>
          <dd>
            <bdi>{employee.legalEntityId ?? "—"}</bdi>
          </dd>
        </div>
        <div>
          <dt>{ar ? "العلامة التجارية" : "Brand"}</dt>
          <dd>
            <bdi>{employee.brandId ?? "—"}</bdi>
          </dd>
        </div>
      </dl>
    </section>
  );
}

function Section<T>({
  ar,
  state,
  titleAr,
  titleEn,
  emptyAr,
  emptyEn,
  render,
}: {
  readonly ar: boolean;
  readonly state: EmployeeSectionState<T>;
  readonly titleAr: string;
  readonly titleEn: string;
  readonly emptyAr: string;
  readonly emptyEn: string;
  readonly render: (item: T) => ReactNode;
}) {
  if (state.kind === "permission-limited") return null;
  return (
    <section className="employee-detail-section">
      <h3>{ar ? titleAr : titleEn}</h3>
      {state.kind !== "success" ? (
        <p role="alert">{employeeSectionFailureMessage(state.kind, ar)}</p>
      ) : state.items.length === 0 ? (
        <p>{ar ? emptyAr : emptyEn}</p>
      ) : (
        <ul>
          {state.items.map((item, index) => (
            <li key={itemKey(item, index)}>{render(item)}</li>
          ))}
        </ul>
      )}
    </section>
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
      "بيانات هذا القسم غير صالحة",
      "This section's data is invalid",
    ],
    conflict: ["تعارضت بيانات هذا القسم", "This section's data is in conflict"],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": [
      "تعذر تحميل هذا القسم",
      "This section could not be loaded",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function AssignmentRow({
  ar,
  assignment,
  onUpdate,
}: {
  readonly ar: boolean;
  readonly assignment: EmployeeAssignmentViewModel;
  readonly onUpdate?: (
    assignment: EmployeeAssignmentViewModel,
  ) => Promise<void>;
}) {
  return (
    <>
      <bdi>{ar ? assignment.positionTitleAr : assignment.positionTitleEn}</bdi>
      {" — "}
      <bdi>{assignment.status}</bdi>
      {onUpdate === undefined ? null : (
        <button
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
          {ar ? "تحديث" : "Update"}
        </button>
      )}
    </>
  );
}

function DocumentSection({
  ar,
  documents,
  canDownload,
  canRevoke,
  revokedDocumentIds,
  onDownload,
  onRevoke,
}: {
  readonly ar: boolean;
  readonly documents: EmployeeSectionState<EmployeeDocumentViewModel>;
  readonly canDownload: boolean;
  readonly canRevoke: boolean;
  readonly revokedDocumentIds: ReadonlySet<string>;
  readonly onDownload?: (fileId: string) => Promise<void>;
  readonly onRevoke?: (documentId: string) => Promise<void>;
}) {
  return (
    <Section
      ar={ar}
      emptyAr="لا توجد وثائق"
      emptyEn="No documents"
      state={documents}
      titleAr="الوثائق"
      titleEn="Documents"
      render={(document) => {
        const revoked =
          document.status === "REVOKED" || revokedDocumentIds.has(document.id);
        return (
          <>
            <bdi>{document.type}</bdi> —{" "}
            <bdi>{revoked ? "REVOKED" : document.status}</bdi>
            {canDownload && !revoked && onDownload !== undefined ? (
              <button
                type="button"
                onClick={() => {
                  void onDownload(document.fileId);
                }}
              >
                {ar ? "تنزيل آمن" : "Secure download"}
              </button>
            ) : null}
            {canRevoke && !revoked && onRevoke !== undefined ? (
              <button
                type="button"
                onClick={() => {
                  void onRevoke(document.id);
                }}
              >
                {ar ? "إلغاء الوثيقة" : "Revoke document"}
              </button>
            ) : null}
          </>
        );
      }}
    />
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

export default EmployeeDetailPage;
