import { useMemo, useState } from "react";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import type { HiringPostEditorViewModel } from "./model";

export function HiringPostListPage({
  locale,
  jobs,
  loading,
}: {
  readonly locale: "ar" | "en";
  readonly jobs: readonly HiringPostEditorViewModel[];
  readonly loading: boolean;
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
        <h1>{ar ? "إعلانات الوظائف" : "Recruitment jobs"}</h1>
        <SpaLink href="/recruitment/jobs/new">
          {ar ? "إنشاء وظيفة" : "Create job"}
        </SpaLink>
      </header>
      <div className="hiring-job-list__filters">
        <label className="md-search-control">
          <span className="visually-hidden">{ar ? "بحث" : "Search"}</span>
          <input
            aria-label={ar ? "بحث" : "Search"}
            placeholder={ar ? "بحث" : "Search"}
            type="search"
            value={query}
            onChange={(event) => setQuery(event.currentTarget.value)}
          />
        </label>
        <label className="md-select-control">
          <span className="visually-hidden">{ar ? "الحالة" : "Status"}</span>
          <select
            aria-label={ar ? "الحالة" : "Status"}
            value={status}
            onChange={(event) => setStatus(event.currentTarget.value)}
          >
            <option value="ALL">{ar ? "الحالة: الكل" : "Status: All"}</option>
            {(["DRAFT", "PUBLISHED", "CLOSED", "ARCHIVED"] as const).map(
              (value) => (
                <option key={value}>{value}</option>
              ),
            )}
          </select>
        </label>
      </div>
      {loading ? (
        <p role="status">{ar ? "جارٍ التحميل" : "Loading jobs"}</p>
      ) : filtered.length === 0 ? (
        <p>{ar ? "لا توجد وظائف" : "No jobs found"}</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>{ar ? "العنوان" : "Title"}</th>
              <th>{ar ? "النطاق" : "Scope"}</th>
              <th>{ar ? "الحالة" : "Status"}</th>
              <th>{ar ? "إغلاق الطلبات" : "Applications close"}</th>
              <th>{ar ? "إجراء" : "Action"}</th>
            </tr>
          </thead>
          <tbody>
            {filtered.map((job) => (
              <tr key={job.id}>
                <td>{ar ? job.title.ar : job.title.en}</td>
                <td>
                  <bdi>
                    {job.outletId ??
                      job.departmentId ??
                      job.brandId ??
                      job.companyId}
                  </bdi>
                </td>
                <td>{job.status}</td>
                <td>
                  <time dateTime={job.applicationsCloseAt}>
                    {new Intl.DateTimeFormat(ar ? "ar-SA" : "en-SA", {
                      dateStyle: "medium",
                      timeStyle: "short",
                      timeZone: "Asia/Riyadh",
                    }).format(new Date(job.applicationsCloseAt))}
                  </time>
                </td>
                <td>
                  <SpaLink href={`/recruitment/jobs/${job.id}/edit`}>
                    {ar ? "فتح" : "Open"}
                  </SpaLink>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}

export default HiringPostListPage;
