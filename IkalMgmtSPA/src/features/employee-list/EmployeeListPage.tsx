import { formatDateOnly } from "@shared/api/adapters/date-time";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import type {
  DocumentExpiryIndicator,
  EmployeeListFilters,
  EmployeeListItem,
  EmployeeListState,
  EmployeeStatus,
} from "./model";

const emptyFilters: EmployeeListFilters = Object.freeze({
  legalEntityId: null,
  departmentId: null,
  brandId: null,
  outletId: null,
  status: null,
  documentExpiry: null,
  query: null,
  page: 0,
  size: 20,
});

export function EmployeeListPage({
  locale,
  scope,
  state = { kind: "disabled" },
  canCreate = false,
  canViewDetail = false,
  filters = emptyFilters,
  lockedFilters = {},
  onFiltersChange,
  onPageChange,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: EmployeeListState;
  readonly canCreate?: boolean;
  readonly canViewDetail?: boolean;
  readonly filters?: EmployeeListFilters;
  readonly lockedFilters?: Readonly<{
    legalEntity?: boolean;
    department?: boolean;
    brand?: boolean;
    outlet?: boolean;
  }>;
  readonly onFiltersChange?: (filters: EmployeeListFilters) => void;
  readonly onPageChange?: (page: number) => void;
}) {
  const ar = locale === "ar";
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
          ? "هذه قائمة محدودة. بيانات الاتصال والهوية والرواتب ومحتوى الوثائق مقيدة؛ تظهر تنبيهات انتهاء مجمعة فقط."
          : "This is a minimal directory. Contact, identity, salary, and document contents are restricted; only aggregate expiry alerts are shown."}
      </p>
      <EmployeeFilters
        filters={filters}
        locale={locale}
        locked={lockedFilters}
        scope={scope}
        onApply={onFiltersChange}
      />
      <section
        className="employee-list-state"
        aria-busy={state.kind === "loading" || state.kind === "submitting"}
        role={isErrorState(state.kind) ? "alert" : "status"}
      >
        <h2>{message(state.kind, ar)}</h2>
        {state.kind === "success" ? (
          <>
            <p>
              {ar ? "إجمالي النتائج من الخادم" : "Server total"}:{" "}
              {state.page.totalElements}
            </p>
            <ul className="employee-list">
              {state.page.employees.map((employee) => (
                <EmployeeCard
                  key={employee.id}
                  canViewDetail={canViewDetail}
                  employee={employee}
                  locale={locale}
                />
              ))}
            </ul>
            <nav aria-label={ar ? "صفحات الموظفين" : "Employee pages"}>
              <button
                disabled={!state.page.hasPrevious}
                type="button"
                onClick={() => {
                  onPageChange?.(state.page.page - 1);
                }}
              >
                {ar ? "الصفحة السابقة" : "Previous page"}
              </button>
              <span>
                {ar ? "الصفحة" : "Page"} {state.page.page + 1} /{" "}
                {Math.max(state.page.totalPages, 1)}
              </span>
              <button
                disabled={!state.page.hasNext}
                type="button"
                onClick={() => {
                  onPageChange?.(state.page.page + 1);
                }}
              >
                {ar ? "الصفحة التالية" : "Next page"}
              </button>
            </nav>
          </>
        ) : state.kind === "loading" || state.kind === "submitting" ? null : (
          <p>
            {state.kind === "disabled"
              ? ar
                ? "لا يتم تحميل بيانات الموظفين حتى اكتمال عقد الجلسة وتفعيل الوحدة."
                : "Employee data is not loaded until the session contract and module activation are complete."
              : message(state.kind, ar)}
          </p>
        )}
      </section>
    </section>
  );
}

function EmployeeFilters({
  filters,
  locale,
  locked,
  scope,
  onApply,
}: {
  readonly filters: EmployeeListFilters;
  readonly locale: "ar" | "en";
  readonly locked: Readonly<{
    legalEntity?: boolean;
    department?: boolean;
    brand?: boolean;
    outlet?: boolean;
  }>;
  readonly scope: CurrentScope;
  readonly onApply?: (filters: EmployeeListFilters) => void;
}) {
  const ar = locale === "ar";
  return (
    <form
      className="employee-list-filters"
      role="search"
      onSubmit={(event) => {
        event.preventDefault();
        const data = new FormData(event.currentTarget);
        onApply?.({
          legalEntityId: field(data, "legalEntityId"),
          departmentId: field(data, "departmentId"),
          brandId: field(data, "brandId"),
          outletId: field(data, "outletId"),
          status: field(data, "status") as EmployeeStatus | null,
          documentExpiry: field(
            data,
            "documentExpiry",
          ) as DocumentExpiryIndicator | null,
          query: field(data, "query"),
          page: 0,
          size: Number(field(data, "size") ?? "20"),
        });
      }}
    >
      <label className="md-search-control">
        <span className="visually-hidden">{ar ? "البحث" : "Search"}</span>
        <input
          aria-label={ar ? "البحث" : "Search"}
          autoComplete="off"
          defaultValue={filters.query ?? ""}
          maxLength={200}
          name="query"
          placeholder={ar ? "البحث" : "Search"}
          type="search"
        />
      </label>
      <ScopeFilter
        label={ar ? "الكيان القانوني" : "Legal entity"}
        locked={locked.legalEntity === true}
        name="legalEntityId"
        scopeLabel={scope.legalEntity?.label}
        value={filters.legalEntityId}
      />
      <ScopeFilter
        label={ar ? "القسم" : "Department"}
        locked={locked.department === true}
        name="departmentId"
        scopeLabel={scope.department?.label}
        value={filters.departmentId}
      />
      <ScopeFilter
        label={ar ? "العلامة التجارية" : "Brand"}
        locked={locked.brand === true}
        name="brandId"
        scopeLabel={scope.brand?.label}
        value={filters.brandId}
      />
      <ScopeFilter
        label={ar ? "المنفذ" : "Outlet"}
        locked={locked.outlet === true}
        name="outletId"
        scopeLabel={scope.outlet?.label}
        value={filters.outletId}
      />
      <label className="md-select-control">
        <span className="visually-hidden">
          {ar ? "حالة الموظف" : "Employee status"}
        </span>
        <select
          aria-label={ar ? "حالة الموظف" : "Employee status"}
          defaultValue={filters.status ?? ""}
          name="status"
        >
          <option value="">
            {ar ? "حالة الموظف: الكل" : "Employee status: All"}
          </option>
          {(["ACTIVE", "ON_LEAVE", "SUSPENDED", "TERMINATED"] as const).map(
            (status) => (
              <option key={status} value={status}>
                {status}
              </option>
            ),
          )}
        </select>
      </label>
      <label className="md-select-control">
        <span className="visually-hidden">
          {ar ? "انتهاء الوثائق" : "Document expiry"}
        </span>
        <select
          aria-label={ar ? "انتهاء الوثائق" : "Document expiry"}
          defaultValue={filters.documentExpiry ?? ""}
          name="documentExpiry"
        >
          <option value="">
            {ar ? "انتهاء الوثائق: الكل" : "Document expiry: All"}
          </option>
          {(["EXPIRED", "EXPIRING_SOON", "CURRENT", "NONE"] as const).map(
            (indicator) => (
              <option key={indicator} value={indicator}>
                {indicator}
              </option>
            ),
          )}
        </select>
      </label>
      <label className="md-select-control">
        <span className="visually-hidden">
          {ar ? "حجم الصفحة" : "Page size"}
        </span>
        <select
          aria-label={ar ? "حجم الصفحة" : "Page size"}
          defaultValue={String(filters.size)}
          name="size"
        >
          {[10, 20, 50, 100].map((size) => (
            <option key={size} value={size}>
              {size}
            </option>
          ))}
        </select>
      </label>
      <button type="submit">{ar ? "تطبيق المرشحات" : "Apply filters"}</button>
      <p>
        {ar
          ? "تُطبّق المرشحات والبحث والترقيم على الخادم ضمن النطاقات المطابقة فقط."
          : "Filters, search, and pagination run on the server within exact assigned scopes only."}
      </p>
    </form>
  );
}

function ScopeFilter({
  label,
  locked,
  name,
  scopeLabel,
  value,
}: {
  readonly label: string;
  readonly locked: boolean;
  readonly name: string;
  readonly scopeLabel?: string | undefined;
  readonly value: string | null;
}) {
  return (
    <label>
      {label}
      <input
        defaultValue={value ?? ""}
        name={name}
        pattern="[0-9a-fA-F-]{36}"
        readOnly={locked}
        title={locked ? scopeLabel : undefined}
      />
      {locked && scopeLabel ? <small>{scopeLabel}</small> : null}
    </label>
  );
}

function EmployeeCard({
  employee,
  locale,
  canViewDetail,
}: {
  readonly employee: EmployeeListItem;
  readonly locale: "ar" | "en";
  readonly canViewDetail: boolean;
}) {
  const ar = locale === "ar";
  return (
    <li>
      <article>
        <h3 lang={ar ? "ar" : "en"}>
          {ar ? employee.fullNameAr : employee.fullNameEn}
        </h3>
        <p lang={ar ? "en" : "ar"}>
          {ar ? employee.fullNameEn : employee.fullNameAr}
        </p>
        <dl>
          <Field
            label={ar ? "الرقم الوظيفي" : "Employee number"}
            value={employee.employeeNumber}
          />
          <Field label={ar ? "الحالة" : "Status"} value={employee.status} />
          <div>
            <dt>{ar ? "تاريخ التعيين" : "Hire date"}</dt>
            <dd>
              <time dateTime={employee.hireDate}>
                {formatDateOnly(employee.hireDate, locale)}
              </time>
            </dd>
          </div>
          <Field
            label={ar ? "الكيان القانوني" : "Legal entity"}
            value={employee.legalEntityId}
          />
          {employee.departmentId ? (
            <Field
              label={ar ? "القسم" : "Department"}
              value={employee.departmentId}
            />
          ) : null}
          {employee.brandId ? (
            <Field
              label={ar ? "العلامة التجارية" : "Brand"}
              value={employee.brandId}
            />
          ) : null}
          {employee.outletId ? (
            <Field label={ar ? "المنفذ" : "Outlet"} value={employee.outletId} />
          ) : null}
        </dl>
        <DocumentExpiry employee={employee} locale={locale} />
        {canViewDetail ? (
          <SpaLink href={`/hr/employees/${employee.id}`}>
            {ar ? "عرض التفاصيل" : "View detail"}
          </SpaLink>
        ) : null}
      </article>
    </li>
  );
}

function Field({
  label,
  value,
}: {
  readonly label: string;
  readonly value: string;
}) {
  return (
    <div>
      <dt>{label}</dt>
      <dd>
        <bdi>{value}</bdi>
      </dd>
    </div>
  );
}

function DocumentExpiry({
  employee,
  locale,
}: {
  readonly employee: EmployeeListItem;
  readonly locale: "ar" | "en";
}) {
  const ar = locale === "ar";
  const labels = {
    NONE: ar ? "لا توجد وثائق سارية" : "No current documents",
    CURRENT: ar ? "الوثائق سارية" : "Documents current",
    EXPIRING_SOON: ar ? "وثيقة تنتهي قريباً" : "Document expiring soon",
    EXPIRED: ar ? "توجد وثيقة منتهية" : "Expired document",
  } as const;
  return (
    <p
      className={`employee-document-alert employee-document-alert--${employee.documentExpiryIndicator.toLowerCase()}`}
    >
      <strong>{labels[employee.documentExpiryIndicator]}</strong>
      {employee.nearestDocumentExpiryDate ? (
        <>
          {" "}
          ·{" "}
          <time dateTime={employee.nearestDocumentExpiryDate}>
            {formatDateOnly(employee.nearestDocumentExpiryDate, locale)}
          </time>
        </>
      ) : null}
    </p>
  );
}

function field(data: FormData, name: string): string | null {
  const value = data.get(name);
  if (typeof value !== "string" || value.trim() === "") return null;
  return value.trim();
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
