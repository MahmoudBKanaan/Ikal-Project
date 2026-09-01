import { useState } from "react";

import type { CurrentScope } from "@shared/scope/current-scope";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import {
  applicationCvScanStates,
  applicationInterviewStatuses,
  applicationStatuses,
  defaultApplicationFilters,
  type ApplicationFilters,
  type ApplicationListItem,
  type ApplicationsListState,
} from "./model";
import { preserveApplicationReturnFilters } from "./queue-policy";

export function ApplicationsListPage({
  locale,
  scope,
  state = { kind: "disabled" },
  filters = defaultApplicationFilters,
  canOpenDetail = false,
  onFiltersChange,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: ApplicationsListState;
  readonly filters?: ApplicationFilters;
  readonly canOpenDetail?: boolean;
  readonly onFiltersChange?: (filters: ApplicationFilters) => void;
}) {
  const ar = locale === "ar";
  void scope;
  const page = state.kind === "success" ? state.page : null;
  const activeFilterCount = activeApplicationFilterCount(filters);
  const [filtersExpanded, setFiltersExpanded] = useState(
    () => activeFilterCount > 0,
  );
  return (
    <section aria-labelledby="applications-title" className="applications-page">
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "التوظيف", "الطلبات"]
            : ["Home", "Recruitment", "Applications"]
        }
        title={ar ? "طلبات التوظيف" : "Applications"}
      />
      <header className="applications-page-header">
        <div className="applications-page-header__copy">
          <span>{ar ? "مساحة التوظيف" : "Recruitment workspace"}</span>
          <h1 id="applications-title">
            {ar ? "طلبات التوظيف" : "Applications"}
          </h1>
        </div>
        {onFiltersChange ? (
          <button
            aria-controls="applications-filter-panel"
            aria-expanded={filtersExpanded}
            aria-label={
              filtersExpanded
                ? ar
                  ? "إخفاء المرشحات"
                  : "Hide filters"
                : ar
                  ? "إظهار المرشحات"
                  : "Show filters"
            }
            className="applications-filter-toggle"
            onClick={() => {
              setFiltersExpanded((expanded) => !expanded);
            }}
            type="button"
          >
            <span
              aria-hidden="true"
              className="applications-filter-toggle__icon"
            >
              <svg viewBox="0 0 24 24">
                <path d="M4 5.5A1.5 1.5 0 0 1 5.5 4h13A1.5 1.5 0 0 1 20 5.5c0 .36-.13.7-.36.97L14 12.92V18a1 1 0 0 1-.45.83l-3 2A1 1 0 0 1 9 20v-7.08L4.36 6.47A1.5 1.5 0 0 1 4 5.5Z" />
              </svg>
            </span>
            <span>
              {filtersExpanded
                ? ar
                  ? "إخفاء المرشحات"
                  : "Hide filters"
                : ar
                  ? "إظهار المرشحات"
                  : "Show filters"}
            </span>
            {activeFilterCount > 0 ? (
              <span
                aria-hidden="true"
                className="applications-filter-toggle__badge"
              >
                {activeFilterCount}
              </span>
            ) : null}
            <span
              aria-hidden="true"
              className="applications-filter-toggle__chevron"
              data-expanded={filtersExpanded}
            >
              <svg focusable="false" viewBox="0 0 24 24">
                <path d="m7 10 5 5 5-5" />
              </svg>
            </span>
          </button>
        ) : null}
      </header>
      <div className="applications-layout">
        <section
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          className="applications-state"
          role={isErrorState(state.kind) ? "alert" : "status"}
        >
          <h2>{message(state.kind, ar)}</h2>
          {onFiltersChange && filtersExpanded ? (
            <div
              aria-label={ar ? "مرشحات طلبات التوظيف" : "Application filters"}
              className="applications-filters"
              id="applications-filter-panel"
              role="group"
            >
              <header className="applications-filters__header">
                <span aria-hidden="true" className="applications-filters__icon">
                  <svg viewBox="0 0 24 24">
                    <path d="M4 5.5A1.5 1.5 0 0 1 5.5 4h13A1.5 1.5 0 0 1 20 5.5c0 .36-.13.7-.36.97L14 12.92V18a1 1 0 0 1-.45.83l-3 2A1 1 0 0 1 9 20v-7.08L4.36 6.47A1.5 1.5 0 0 1 4 5.5Z" />
                  </svg>
                </span>
                <div>
                  <h3>{ar ? "تصفية قائمة المتقدمين" : "Filter applicants"}</h3>
                  <p>
                    {ar
                      ? "ضيّق النتائج حسب الوظيفة والحالة والسيرة والمقابلة."
                      : "Refine the queue by job, status, CV, and interview."}
                  </p>
                </div>
                <span className="applications-filters__count">
                  <strong>{activeFilterCount}</strong>
                  <small>{ar ? "نشط" : "active"}</small>
                </span>
              </header>
              <label className="applications-filter-field">
                <span className="applications-filter-field__label">
                  {ar ? "معرّف الوظيفة" : "Job identifier"}
                </span>
                <input
                  onChange={(event) => {
                    onFiltersChange({
                      ...filters,
                      page: 0,
                      jobPostId: event.currentTarget.value.trim() || null,
                    });
                  }}
                  placeholder={
                    ar ? "أدخل معرّف الوظيفة" : "Enter job identifier"
                  }
                  value={filters.jobPostId ?? ""}
                />
              </label>
              <label className="applications-filter-field md-select-control">
                <span className="applications-filter-field__label">
                  {ar ? "الحالة" : "Status"}
                </span>
                <select
                  aria-label={ar ? "الحالة" : "Status"}
                  onChange={(event) => {
                    onFiltersChange({
                      ...filters,
                      page: 0,
                      status: (event.currentTarget.value ||
                        null) as ApplicationFilters["status"],
                    });
                  }}
                  value={filters.status ?? ""}
                >
                  <option value="">{ar ? "كل الحالات" : "All statuses"}</option>
                  {applicationStatuses.map((status) => (
                    <option key={status} value={status}>
                      {operationalValueLabel(status, ar)}
                    </option>
                  ))}
                </select>
              </label>
              <label className="applications-filter-field md-select-control">
                <span className="applications-filter-field__label">
                  {ar ? "السيرة الذاتية" : "CV availability"}
                </span>
                <select
                  aria-label={ar ? "السيرة" : "CV"}
                  onChange={(event) => {
                    onFiltersChange({
                      ...filters,
                      page: 0,
                      hasCv: parseTriState(event.currentTarget.value),
                    });
                  }}
                  value={triStateValue(filters.hasCv)}
                >
                  <option value="">
                    {ar ? "أي حالة" : "Any availability"}
                  </option>
                  <option value="true">{ar ? "موجودة" : "Present"}</option>
                  <option value="false">{ar ? "غير موجودة" : "Absent"}</option>
                </select>
              </label>
              <label className="applications-filter-field md-select-control">
                <span className="applications-filter-field__label">
                  {ar ? "فحص السيرة" : "CV scan"}
                </span>
                <select
                  aria-label={ar ? "فحص السيرة" : "CV scan"}
                  onChange={(event) => {
                    onFiltersChange({
                      ...filters,
                      page: 0,
                      cvScanStatus: (event.currentTarget.value ||
                        null) as ApplicationFilters["cvScanStatus"],
                    });
                  }}
                  value={filters.cvScanStatus ?? ""}
                >
                  <option value="">
                    {ar ? "كل نتائج الفحص" : "Any scan result"}
                  </option>
                  {applicationCvScanStates.map((scan) => (
                    <option key={scan} value={scan}>
                      {operationalValueLabel(scan, ar)}
                    </option>
                  ))}
                </select>
              </label>
              <label className="applications-filter-field md-select-control">
                <span className="applications-filter-field__label">
                  {ar ? "توفر المقابلة" : "Interview availability"}
                </span>
                <select
                  aria-label={ar ? "المقابلة" : "Interview"}
                  onChange={(event) => {
                    onFiltersChange({
                      ...filters,
                      page: 0,
                      hasInterview: parseTriState(event.currentTarget.value),
                    });
                  }}
                  value={triStateValue(filters.hasInterview)}
                >
                  <option value="">
                    {ar ? "أي حالة" : "Any availability"}
                  </option>
                  <option value="true">{ar ? "مجدولة" : "Present"}</option>
                  <option value="false">{ar ? "غير مجدولة" : "Absent"}</option>
                </select>
              </label>
              <label className="applications-filter-field md-select-control">
                <span className="applications-filter-field__label">
                  {ar ? "حالة المقابلة" : "Interview status"}
                </span>
                <select
                  aria-label={ar ? "حالة المقابلة" : "Interview status"}
                  onChange={(event) => {
                    onFiltersChange({
                      ...filters,
                      page: 0,
                      interviewStatus: (event.currentTarget.value ||
                        null) as ApplicationFilters["interviewStatus"],
                    });
                  }}
                  value={filters.interviewStatus ?? ""}
                >
                  <option value="">{ar ? "كل الحالات" : "Any status"}</option>
                  {applicationInterviewStatuses.map((status) => (
                    <option key={status} value={status}>
                      {operationalValueLabel(status, ar)}
                    </option>
                  ))}
                </select>
              </label>
              <footer className="applications-filters__actions">
                <span>
                  {activeFilterCount === 0
                    ? ar
                      ? "يتم عرض جميع الطلبات"
                      : "Showing all applications"
                    : ar
                      ? "تم تطبيق المرشحات على القائمة"
                      : "Filters are applied to the queue"}
                </span>
                <button
                  disabled={activeFilterCount === 0}
                  onClick={() => {
                    onFiltersChange(defaultApplicationFilters);
                  }}
                  type="button"
                >
                  {ar ? "مسح المرشحات" : "Clear filters"}
                </button>
              </footer>
            </div>
          ) : null}
          {page !== null ? (
            <>
              <ul className="applications-list">
                {page.applications.map((application) => (
                  <li key={application.id}>
                    {renderRow(application, locale, ar, canOpenDetail, filters)}
                  </li>
                ))}
              </ul>
              <nav
                className="applications-pagination"
                aria-label={ar ? "صفحات الطلبات" : "Application pages"}
              >
                <p>
                  {ar
                    ? `صفحة ${String(page.page + 1)} من ${String(Math.max(page.totalPages, 1))} — ${String(page.totalElements)} طلب`
                    : `Page ${String(page.page + 1)} of ${String(Math.max(page.totalPages, 1))} — ${String(page.totalElements)} applications`}
                </p>
                <button
                  disabled={!page.hasPrevious || !onFiltersChange}
                  onClick={() => {
                    onFiltersChange?.({
                      ...filters,
                      page: Math.max(0, filters.page - 1),
                    });
                  }}
                  type="button"
                >
                  {ar ? "السابق" : "Previous"}
                </button>
                <button
                  disabled={!page.hasNext || !onFiltersChange}
                  onClick={() => {
                    onFiltersChange?.({
                      ...filters,
                      page: filters.page + 1,
                    });
                  }}
                  type="button"
                >
                  {ar ? "التالي" : "Next"}
                </button>
              </nav>
            </>
          ) : state.kind === "disabled" ? (
            <p>
              {ar
                ? "لا يتم تحميل بيانات المتقدمين حتى اكتمال عقد الجلسة وتفعيل الوحدة."
                : "Applicant data is not loaded until the session contract and module activation are complete."}
            </p>
          ) : null}
        </section>
      </div>
    </section>
  );
}

function renderRow(
  application: ApplicationListItem,
  locale: "ar" | "en",
  ar: boolean,
  canOpenDetail: boolean,
  filters: ApplicationFilters,
) {
  return (
    <article>
      <h3>{application.applicantName}</h3>
      <dl>
        <div>
          <dt>{ar ? "التواصل" : "Contact"}</dt>
          <dd>
            <bdi>{application.maskedEmail}</bdi>
            <br />
            <bdi>{application.maskedPhone}</bdi>
          </dd>
        </div>
        <div>
          <dt>{ar ? "الحالة" : "Status"}</dt>
          <dd>
            <bdi>{operationalValueLabel(application.status, ar)}</bdi>
          </dd>
        </div>
        <div>
          <dt>{ar ? "تاريخ التقديم" : "Submitted"}</dt>
          <dd>
            <time dateTime={application.submittedAt}>
              {formatRiyadhInstant(application.submittedAt, locale)}
            </time>
          </dd>
        </div>
        <div>
          <dt>{ar ? "معرّف الوظيفة" : "Job identifier"}</dt>
          <dd>
            <bdi>{application.jobPostId}</bdi>
          </dd>
        </div>
        <div>
          <dt>{ar ? "السيرة" : "CV"}</dt>
          <dd>
            <bdi>
              {application.cvPresent
                ? application.cvScanStatus
                : ar
                  ? "غير موجودة"
                  : "None"}
            </bdi>
          </dd>
        </div>
        <div>
          <dt>{ar ? "المقابلة" : "Interview"}</dt>
          <dd>
            <bdi>
              {application.interviewStatus ?? (ar ? "غير مجدولة" : "None")}
            </bdi>
          </dd>
        </div>
      </dl>
      {canOpenDetail ? (
        <SpaLink
          href={`/recruitment/applications/${application.id}`}
          onClick={() => {
            preserveApplicationReturnFilters(filters);
          }}
        >
          {ar ? "عرض التفاصيل" : "View detail"}
        </SpaLink>
      ) : (
        <p>{ar ? "التفاصيل غير متاحة" : "Detail is unavailable"}</p>
      )}
    </article>
  );
}

function parseTriState(value: string): boolean | null {
  if (value === "true") return true;
  if (value === "false") return false;
  return null;
}

function triStateValue(value: boolean | null) {
  if (value === true) return "true";
  if (value === false) return "false";
  return "";
}

function activeApplicationFilterCount(filters: ApplicationFilters): number {
  return [
    filters.jobPostId,
    filters.status,
    filters.hasCv,
    filters.cvScanStatus,
    filters.hasInterview,
    filters.interviewStatus,
  ].filter((value) => value !== null).length;
}

function message(kind: ApplicationsListState["kind"], ar: boolean) {
  const messages = {
    loading: ["جارٍ تحميل الطلبات", "Loading applications"],
    empty: ["لا توجد طلبات", "No applications"],
    "filtered-empty": ["لا توجد نتائج مطابقة", "No matching applications"],
    "permission-limited": [
      "الوصول غير متاح",
      "Application access is unavailable",
    ],
    validation: [
      "تعذر التحقق من المرشحات",
      "Application filter validation failed",
    ],
    conflict: [
      "تغيرت البيانات على الخادم",
      "Applications changed on the server",
    ],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": [
      "خدمة التوظيف غير متاحة",
      "Recruitment service is unavailable",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["قائمة الطلبات غير متاحة", "Applications List is unavailable"],
    submitting: ["جارٍ تحديث الطلبات", "Updating applications"],
    "not-found": ["الصفحة غير متاحة", "Page unavailable"],
    success: ["قائمة طلبات التوظيف", "Recruitment applications"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function isErrorState(kind: ApplicationsListState["kind"]) {
  return [
    "validation",
    "conflict",
    "rate-limited",
    "integration-error",
    "offline",
    "not-found",
  ].includes(kind);
}

export default ApplicationsListPage;
