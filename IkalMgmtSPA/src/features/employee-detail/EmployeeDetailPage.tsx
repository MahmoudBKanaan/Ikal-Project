import { formatDateOnly } from "@shared/api/adapters/date-time";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";

import type { EmployeeDetailState } from "./model";

export function EmployeeDetailPage({
  employeeId,
  locale,
  scope,
  state = { kind: "disabled" },
  canEdit = false,
  fileAdapterAvailable = false,
}: {
  readonly employeeId: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: EmployeeDetailState;
  readonly canEdit?: boolean;
  readonly fileAdapterAvailable?: boolean;
}) {
  const ar = locale === "ar";
  void scope;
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
      <div className="employee-detail-layout">
        <section
          className="employee-detail-state"
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          role={isErrorState(state.kind) ? "alert" : "status"}
        >
          <h2>{message(state.kind, ar)}</h2>
          {state.kind === "success" ? (
            <>
              <dl className="employee-detail-fields">
                <div>
                  <dt>{ar ? "الاسم بالعربية" : "Arabic name"}</dt>
                  <dd lang="ar">{state.employee.fullNameAr}</dd>
                </div>
                <div>
                  <dt>{ar ? "الاسم بالإنجليزية" : "English name"}</dt>
                  <dd lang="en">{state.employee.fullNameEn}</dd>
                </div>
                <div>
                  <dt>{ar ? "الرقم الوظيفي" : "Employee number"}</dt>
                  <dd>
                    <bdi>{state.employee.employeeNumber}</bdi>
                  </dd>
                </div>
                <div>
                  <dt>{ar ? "الهاتف" : "Phone"}</dt>
                  <dd>
                    <bdi>{state.employee.maskedPhone}</bdi>
                  </dd>
                </div>
                <div>
                  <dt>{ar ? "البريد الإلكتروني" : "Email"}</dt>
                  <dd>
                    <bdi>
                      {state.employee.maskedEmail ??
                        (ar ? "غير متوفر" : "Not provided")}
                    </bdi>
                  </dd>
                </div>
                <div>
                  <dt>{ar ? "الحالة" : "Status"}</dt>
                  <dd>
                    <bdi>{state.employee.status}</bdi>
                  </dd>
                </div>
                <div>
                  <dt>{ar ? "تاريخ التعيين" : "Hire date"}</dt>
                  <dd>
                    <time dateTime={state.employee.hireDate}>
                      {formatDateOnly(state.employee.hireDate, locale)}
                    </time>
                  </dd>
                </div>
                <div>
                  <dt>{ar ? "الكيان القانوني" : "Legal entity"}</dt>
                  <dd>
                    <bdi>{state.employee.legalEntityId ?? "—"}</bdi>
                  </dd>
                </div>
                <div>
                  <dt>{ar ? "العلامة التجارية" : "Brand"}</dt>
                  <dd>
                    <bdi>{state.employee.brandId ?? "—"}</bdi>
                  </dd>
                </div>
              </dl>
              {canEdit ? (
                <SpaLink href={`/hr/employees/${employeeId}/edit`}>
                  {ar ? "تعديل الموظف" : "Edit employee"}
                </SpaLink>
              ) : null}
              <section aria-labelledby="employee-restricted-sections">
                <h3 id="employee-restricted-sections">
                  {ar ? "الأقسام المقيدة" : "Restricted sections"}
                </h3>
                <p>
                  {ar
                    ? `${fileAdapterAvailable ? "" : "الوثائق غير متاحة لأن مخزن الملفات المحلي غير مفعل. "}طلبات الموارد البشرية وحالة الحساب والخط الزمني وسجل التدقيق تتطلب عقودًا مستقلة.`
                    : `Documents, HR requests, account status, timeline, and audit trail require independent contracts.${fileAdapterAvailable ? "" : " Local private file storage is not enabled, so document controls remain hidden."}`}
                </p>
              </section>
            </>
          ) : (
            <p>
              {ar
                ? "لا يتم تحميل بيانات الموظف الحساسة حتى اكتمال عقد الجلسة وتفعيل الوحدة."
                : "Sensitive employee data is not loaded until the session contract and module activation are complete."}
            </p>
          )}
        </section>
        <aside
          className="employee-detail-contract"
          aria-label={ar ? "حالة الخصوصية" : "Privacy status"}
        >
          <h2>{ar ? "وصول حساس ومدقق" : "Sensitive audited access"}</h2>
          <p>{ar ? "موقوف بأمان" : "Safely disabled"}</p>
        </aside>
      </div>
    </section>
  );
}

function message(kind: EmployeeDetailState["kind"], ar: boolean) {
  const messages = {
    loading: ["جارٍ تحميل الموظف", "Loading employee"],
    empty: ["لا توجد بيانات", "No employee detail"],
    "filtered-empty": ["لا توجد نتيجة مطابقة", "No matching employee"],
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

export default EmployeeDetailPage;
