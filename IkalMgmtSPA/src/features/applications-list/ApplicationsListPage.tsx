import type { CurrentScope } from "@shared/scope/current-scope";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import type { ApplicationsListState } from "./model";

export function ApplicationsListPage({
  locale,
  scope,
  state = { kind: "disabled" },
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: ApplicationsListState;
}) {
  const ar = locale === "ar";
  void scope;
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
      <h1 id="applications-title">{ar ? "طلبات التوظيف" : "Applications"}</h1>
      <div className="applications-layout">
        <section
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          className="applications-state"
          role={isErrorState(state.kind) ? "alert" : "status"}
        >
          <h2>{message(state.kind, ar)}</h2>
          {state.kind === "success" ? (
            <ul className="applications-list">
              {state.applications.map((application) => (
                <li key={application.id}>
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
                          <bdi>{application.status}</bdi>
                        </dd>
                      </div>
                      <div>
                        <dt>{ar ? "تاريخ التقديم" : "Submitted"}</dt>
                        <dd>
                          <time dateTime={application.submittedAt}>
                            {formatRiyadhInstant(
                              application.submittedAt,
                              locale,
                            )}
                          </time>
                        </dd>
                      </div>
                      <div>
                        <dt>{ar ? "معرّف الوظيفة" : "Job identifier"}</dt>
                        <dd>
                          <bdi>{application.jobPostId}</bdi>
                        </dd>
                      </div>
                    </dl>
                    <SpaLink
                      href={`/recruitment/applications/${application.id}`}
                    >
                      {ar ? "عرض التفاصيل" : "View detail"}
                    </SpaLink>
                  </article>
                </li>
              ))}
            </ul>
          ) : (
            <p>
              {ar
                ? "لا يتم تحميل بيانات المتقدمين حتى اكتمال عقد الجلسة وتفعيل الوحدة."
                : "Applicant data is not loaded until the session contract and module activation are complete."}
            </p>
          )}
        </section>
        <aside
          className="applications-contract"
          aria-label={
            ar
              ? "حالة عقد خصوصية التوظيف"
              : "Recruitment privacy contract status"
          }
        >
          <h2>{ar ? "حالة التفعيل" : "Activation status"}</h2>
          <p>
            {state.kind === "disabled"
              ? ar
                ? "موقوفة بأمان"
                : "Safely disabled"
              : ar
                ? "متصلة بالخادم"
                : "Backend connected"}
          </p>
        </aside>
      </div>
    </section>
  );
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
