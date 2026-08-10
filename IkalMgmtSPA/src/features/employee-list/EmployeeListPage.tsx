import { formatDateOnly } from "@shared/api/adapters/date-time";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";

import type { EmployeeListState } from "./model";

export function EmployeeListPage({
  locale,
  scope,
  state = { kind: "disabled" },
  canCreate = false,
  canViewDetail = false,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: EmployeeListState;
  readonly canCreate?: boolean;
  readonly canViewDetail?: boolean;
}) {
  const ar = locale === "ar";
  void scope;
  return (
    <section className="employee-list-page" aria-labelledby="employees-title">
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "الموارد البشرية", "الموظفون"]
            : ["Home", "HR", "Employees"]
        }
        title={ar ? "الموظفون" : "Employees"}
      />
      <h1 id="employees-title">{ar ? "الموظفون" : "Employees"}</h1>
      {canCreate ? (
        <SpaLink href="/hr/employees/new/edit">
          {ar ? "إنشاء موظف" : "Create employee"}
        </SpaLink>
      ) : null}
      <p className="privacy-warning" role="note">
        {ar
          ? "هذه قائمة محدودة. بيانات الاتصال والهوية والرواتب والوثائق مقيدة."
          : "This is a minimal directory. Contact, identity, salary, and document fields are restricted."}
      </p>
      <form
        className="employee-list-filters"
        onSubmit={(event) => {
          event.preventDefault();
        }}
        role="search"
      >
        <label>
          {ar ? "البحث" : "Search"}
          <input
            autoComplete="off"
            maxLength={200}
            name="employee-search"
            placeholder={
              ar ? "الاسم أو الرقم الوظيفي" : "Name or employee number"
            }
            type="search"
          />
        </label>
        <p>
          {ar
            ? "يبقى نص البحث في الذاكرة ولا يُضاف إلى عنوان الصفحة."
            : "Search text stays in memory and is never added to the page URL."}
        </p>
      </form>
      <section
        className="employee-list-state"
        aria-busy={state.kind === "loading" || state.kind === "submitting"}
        role={isErrorState(state.kind) ? "alert" : "status"}
      >
        <h2>{message(state.kind, ar)}</h2>
        {state.kind === "success" ? (
          <ul className="employee-list">
            {state.employees.map((employee) => (
              <li key={employee.id}>
                <article>
                  <h3 lang={ar ? "ar" : "en"}>
                    {ar ? employee.fullNameAr : employee.fullNameEn}
                  </h3>
                  <p lang={ar ? "en" : "ar"}>
                    {ar ? employee.fullNameEn : employee.fullNameAr}
                  </p>
                  <dl>
                    <div>
                      <dt>{ar ? "الرقم الوظيفي" : "Employee number"}</dt>
                      <dd>
                        <bdi>{employee.employeeNumber}</bdi>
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
                        <bdi>{employee.legalEntityId}</bdi>
                      </dd>
                    </div>
                    {employee.brandId ? (
                      <div>
                        <dt>{ar ? "العلامة التجارية" : "Brand"}</dt>
                        <dd>
                          <bdi>{employee.brandId}</bdi>
                        </dd>
                      </div>
                    ) : null}
                  </dl>
                  <p className="employee-list-contract-note">
                    {ar
                      ? "بيانات الفرع وانتهاء الوثائق غير متاحة في عقد القائمة الحالي."
                      : "Outlet and document-expiry indicators are unavailable in the current list contract."}
                  </p>
                  {canViewDetail ? (
                    <SpaLink href={`/hr/employees/${employee.id}`}>
                      {ar ? "عرض التفاصيل" : "View detail"}
                    </SpaLink>
                  ) : null}
                </article>
              </li>
            ))}
          </ul>
        ) : (
          <p>
            {ar
              ? "لا يتم تحميل بيانات الموظفين حتى اكتمال عقد الجلسة وتفعيل الوحدة."
              : "Employee data is not loaded until the session contract and module activation are complete."}
          </p>
        )}
      </section>
    </section>
  );
}

function message(kind: EmployeeListState["kind"], ar: boolean) {
  const messages = {
    loading: ["جارٍ تحميل الموظفين", "Loading employees"],
    empty: ["لا يوجد موظفون", "No employees"],
    "filtered-empty": ["لا توجد نتائج مطابقة", "No matching employees"],
    "permission-limited": ["الوصول غير متاح", "Employee access is unavailable"],
    validation: [
      "تعذر التحقق من المرشحات",
      "Employee filter validation failed",
    ],
    conflict: ["تغيرت البيانات على الخادم", "Employees changed on the server"],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": [
      "خدمة الموارد البشرية غير متاحة",
      "HR service is unavailable",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["قائمة الموظفين غير متاحة", "Employee List is unavailable"],
    submitting: ["جارٍ تحديث القائمة", "Updating employees"],
    "not-found": ["الصفحة غير متاحة", "Page unavailable"],
    success: ["دليل الموظفين", "Employee directory"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function isErrorState(kind: EmployeeListState["kind"]) {
  return [
    "validation",
    "conflict",
    "rate-limited",
    "integration-error",
    "offline",
    "not-found",
  ].includes(kind);
}

export default EmployeeListPage;
