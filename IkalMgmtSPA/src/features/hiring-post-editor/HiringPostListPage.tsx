import { useMemo, useState } from "react";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import {
  scopeSelectionLabel,
  type CurrentScope,
  type ScopeSelection,
} from "@shared/scope/current-scope";
import { hiringJobTypeLabel } from "./job-type-label";
import type { HiringPostEditorViewModel } from "./model";

export function HiringPostListPage({
  locale,
  jobs,
  loading,
  loadFailed = false,
  scope,
}: {
  readonly locale: "ar" | "en";
  readonly jobs: readonly HiringPostEditorViewModel[];
  readonly loading: boolean;
  readonly loadFailed?: boolean;
  readonly scope?: CurrentScope;
}) {
  const ar = locale === "ar";
  const [query, setQuery] = useState("");
  const [status, setStatus] = useState("ALL");
  const filtered = useMemo(
    () =>
      jobs.filter(
        (job) =>
          (status === "ALL" || job.status === status) &&
          `${job.title.en} ${job.title.ar}`
            .toLocaleLowerCase(locale)
            .includes(query.trim().toLocaleLowerCase(locale)),
      ),
    [jobs, locale, query, status],
  );
  return (
    <section className="hiring-job-list" aria-busy={loading}>
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "التوظيف", "الوظائف"]
            : ["Home", "Recruitment", "Jobs"]
        }
        title={ar ? "إعلانات الوظائف" : "Recruitment jobs"}
      />
      <header className="hiring-job-list__header">
        <div className="hiring-job-list__heading">
          <span className="hiring-job-list__heading-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24">
              <path d="M9 6V4.8A1.8 1.8 0 0 1 10.8 3h2.4A1.8 1.8 0 0 1 15 4.8V6" />
              <path d="M5 6h14a2 2 0 0 1 2 2v9.5a2.5 2.5 0 0 1-2.5 2.5h-13A2.5 2.5 0 0 1 3 17.5V8a2 2 0 0 1 2-2Z" />
              <path d="M3 11.5c2.8 1 5.8 1.5 9 1.5s6.2-.5 9-1.5M10 12.8v1.4h4v-1.4" />
            </svg>
          </span>
          <div>
            <span>{ar ? "مساحة التوظيف" : "Recruitment workspace"}</span>
            <h1>{ar ? "إعلانات الوظائف" : "Job posts"}</h1>
            <p>
              {ar
                ? "إدارة الإعلانات الوظيفية وحالتها ومواعيد استقبال الطلبات."
                : "Manage job posts, publication status, and application windows."}
            </p>
          </div>
        </div>
        <SpaLink
          className="hiring-job-list__create-action"
          href="/recruitment/jobs/new"
        >
          <span aria-hidden="true">＋</span>
          {ar ? "إنشاء وظيفة" : "Create job"}
        </SpaLink>
      </header>
      <section
        className="hiring-job-list__filters"
        aria-label={ar ? "البحث والتصفية" : "Search and filters"}
      >
        <div className="hiring-job-list__filter-heading">
          <div>
            <h2>{ar ? "البحث والتصفية" : "Search and filter"}</h2>
            <p>
              {ar
                ? "اعثر على الإعلان المطلوب بسرعة."
                : "Find the job post you need quickly."}
            </p>
          </div>
          <span className="hiring-job-list__result-count">
            {filtered.length.toLocaleString(ar ? "ar-SA" : "en-SA")}{" "}
            {ar ? "نتيجة" : "results"}
          </span>
        </div>
        <div className="hiring-job-list__filter-controls">
          <label className="hiring-job-list__search-control">
            <span className="visually-hidden">{ar ? "بحث" : "Search"}</span>
            <span aria-hidden="true" className="hiring-job-list__control-icon">
              <svg focusable="false" viewBox="0 0 24 24">
                <circle cx="10.75" cy="10.75" r="5.75" />
                <path d="m15 15 4 4" />
              </svg>
            </span>
            <input
              aria-label={ar ? "بحث" : "Search"}
              placeholder={ar ? "ابحث بعنوان الوظيفة" : "Search by job title"}
              type="search"
              value={query}
              onChange={(event) => {
                setQuery(event.currentTarget.value);
              }}
            />
          </label>
          <label className="hiring-job-list__select-control">
            <span className="visually-hidden">{ar ? "الحالة" : "Status"}</span>
            <select
              aria-label={ar ? "الحالة" : "Status"}
              value={status}
              onChange={(event) => {
                setStatus(event.currentTarget.value);
              }}
            >
              <option value="ALL">{ar ? "الحالة: الكل" : "Status: All"}</option>
              {(["DRAFT", "PUBLISHED", "CLOSED", "ARCHIVED"] as const).map(
                (value) => (
                  <option key={value} value={value}>
                    {statusLabel(value, ar)}
                  </option>
                ),
              )}
            </select>
          </label>
        </div>
      </section>
      {loading ? (
        <div className="hiring-job-list__state-card" role="status">
          <span aria-hidden="true">◌</span>
          <p>{ar ? "جارٍ التحميل" : "Loading jobs"}</p>
        </div>
      ) : loadFailed ? (
        <div className="hiring-job-list__state-card" role="alert">
          <span aria-hidden="true">!</span>
          <p>
            {ar
              ? "تعذر تحميل إعلانات الوظائف"
              : "Job posts could not be loaded"}
          </p>
        </div>
      ) : filtered.length === 0 ? (
        <div className="hiring-job-list__state-card">
          <span aria-hidden="true">◇</span>
          <p>{ar ? "لا توجد وظائف" : "No jobs found"}</p>
        </div>
      ) : (
        <ul className="hiring-job-list__cards">
          {filtered.map((job) => {
            const jobScopeDisplay = jobScope(job, scope, locale);
            return (
              <li className="hiring-job-card" key={job.id}>
                <header className="hiring-job-card__header">
                  <div className="hiring-job-card__title">
                    <span aria-hidden="true">
                      {job.status === "PUBLISHED" ? "●" : "○"}
                    </span>
                    <div>
                      <span>{hiringJobTypeLabel(job.jobType, locale)}</span>
                      <h2>{ar ? job.title.ar : job.title.en}</h2>
                    </div>
                  </div>
                  <span
                    className="hiring-job-card__status"
                    data-status={job.status}
                  >
                    {statusLabel(job.status, ar)}
                  </span>
                </header>
                <dl className="hiring-job-card__facts">
                  <div>
                    <dt>{ar ? "النطاق" : "Scope"}</dt>
                    <dd>
                      <span>{jobScopeDisplay.label}</span>
                      <bdi title={jobScopeDisplay.id}>
                        {jobScopeDisplay.name}
                      </bdi>
                    </dd>
                  </div>
                  <div>
                    <dt>{ar ? "إغلاق الطلبات" : "Applications close"}</dt>
                    <dd>
                      <time dateTime={job.applicationsCloseAt}>
                        {new Intl.DateTimeFormat(ar ? "ar-SA" : "en-SA", {
                          dateStyle: "medium",
                          timeStyle: "short",
                          timeZone: "Asia/Riyadh",
                        }).format(new Date(job.applicationsCloseAt))}
                      </time>
                    </dd>
                  </div>
                </dl>
                <footer className="hiring-job-card__footer">
                  <span>{ar ? "إعلان وظيفي" : "Job post"}</span>
                  <SpaLink href={`/recruitment/jobs/${job.id}/edit`}>
                    {ar ? "فتح الإعلان" : "Open post"}
                    <span aria-hidden="true">→</span>
                  </SpaLink>
                </footer>
              </li>
            );
          })}
        </ul>
      )}
    </section>
  );
}

function statusLabel(status: HiringPostEditorViewModel["status"], ar: boolean) {
  const labels = {
    DRAFT: ["مسودة", "Draft"],
    PUBLISHED: ["منشور", "Published"],
    CLOSED: ["مغلق", "Closed"],
    ARCHIVED: ["مؤرشف", "Archived"],
  } as const;
  return labels[status][ar ? 0 : 1];
}

function jobScope(
  job: HiringPostEditorViewModel,
  scope: CurrentScope | undefined,
  locale: "ar" | "en",
) {
  const ar = locale === "ar";
  if (job.outletId !== null)
    return scopeDisplay(
      job.outletId,
      ar ? "فرع" : "Outlet",
      scope?.outlet,
      locale,
      "outlet",
    );
  if (job.departmentId !== null)
    return scopeDisplay(
      job.departmentId,
      ar ? "قسم" : "Department",
      scope?.department,
      locale,
      "department",
    );
  if (job.brandId !== null)
    return scopeDisplay(
      job.brandId,
      ar ? "علامة تجارية" : "Brand",
      scope?.brand,
      locale,
      "brand",
    );
  return scopeDisplay(
    job.companyId,
    ar ? "الشركة" : "Company",
    scope?.company,
    locale,
    "company",
  );
}

function scopeDisplay(
  id: string,
  label: string,
  selection: ScopeSelection | null | undefined,
  locale: "ar" | "en",
  kind: "company" | "brand" | "outlet" | "department",
) {
  const matchesCurrentScope = selection?.id === id;
  return {
    id,
    label,
    name: matchesCurrentScope
      ? scopeSelectionLabel(selection, locale, kind)
      : locale === "ar"
        ? "الاسم غير متاح"
        : "Name unavailable",
  };
}

export default HiringPostListPage;
