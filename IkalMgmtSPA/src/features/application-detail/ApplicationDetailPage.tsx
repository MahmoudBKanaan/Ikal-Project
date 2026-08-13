import type { CurrentScope } from "@shared/scope/current-scope";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import { PageMeta } from "@shared/ui/PageMeta";
import {
  applicationStatuses,
  type ApplicationDetailState,
  type ApplicationStatus,
} from "./model";

export function ApplicationDetailPage({
  locale,
  scope,
  applicationId,
  state = { kind: "disabled" },
  fileAdapterAvailable = false,
  onChangeStatus,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly applicationId: string;
  readonly state?: ApplicationDetailState;
  readonly fileAdapterAvailable?: boolean;
  readonly onChangeStatus?: (status: ApplicationStatus) => Promise<void>;
}) {
  const ar = locale === "ar";
  void scope;
  return (
    <section
      aria-labelledby="application-detail-title"
      className="application-detail-page"
    >
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "التوظيف", "الطلبات", "التفاصيل"]
            : ["Home", "Recruitment", "Applications", "Detail"]
        }
        title={ar ? "تفاصيل طلب التوظيف" : "Application detail"}
      />
      <h1 id="application-detail-title">
        {ar ? "تفاصيل طلب التوظيف" : "Application detail"}
      </h1>
      <bdi className="application-detail-id">{applicationId}</bdi>
      <div className="application-detail-layout">
        <section
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          className="application-detail-state"
          role={isErrorState(state.kind) ? "alert" : "status"}
        >
          <h2>{message(state.kind, ar)}</h2>
          {state.kind === "success" ? (
            <>
              <dl className="application-detail-fields">
                <div>
                  <dt>{ar ? "اسم المتقدم" : "Applicant"}</dt>
                  <dd>{state.application.applicantName}</dd>
                </div>
                <div>
                  <dt>{ar ? "البريد الإلكتروني" : "Email"}</dt>
                  <dd>
                    <bdi>{state.application.applicantEmail}</bdi>
                  </dd>
                </div>
                <div>
                  <dt>{ar ? "الهاتف" : "Phone"}</dt>
                  <dd>
                    <bdi>{state.application.applicantPhone}</bdi>
                  </dd>
                </div>
                <div>
                  <dt>{ar ? "الحالة" : "Status"}</dt>
                  <dd>
                    <bdi>{state.application.status}</bdi>
                  </dd>
                </div>
                <div>
                  <dt>{ar ? "تاريخ التقديم" : "Submitted"}</dt>
                  <dd>
                    <time dateTime={state.application.submittedAt}>
                      {formatRiyadhInstant(
                        state.application.submittedAt,
                        locale,
                      )}
                    </time>
                  </dd>
                </div>
                <div>
                  <dt>{ar ? "معرّف الوظيفة" : "Job identifier"}</dt>
                  <dd>
                    <bdi>{state.application.jobPostId}</bdi>
                  </dd>
                </div>
              </dl>
              <section aria-labelledby="cover-letter-title">
                <h3 id="cover-letter-title">
                  {ar ? "خطاب التقديم" : "Cover letter"}
                </h3>
                <p>{state.application.coverLetter}</p>
              </section>
              {fileAdapterAvailable ? (
                <section aria-labelledby="cv-title">
                  <h3 id="cv-title">{ar ? "السيرة الذاتية" : "CV"}</h3>
                  <button disabled={!state.canDownloadCv} type="button">
                    {ar ? "طلب تنزيل آمن" : "Request secure download"}
                  </button>
                </section>
              ) : null}
              <section
                aria-labelledby="restricted-sections-title"
                className="application-detail-restricted-sections"
              >
                <h3 id="restricted-sections-title">
                  {ar ? "السجل الداخلي" : "Restricted record"}
                </h3>
                <p>
                  {ar
                    ? "ملخص الوظيفة والخط الزمني والملاحظات ومعلومات التدقيق غير متاحة حتى يوفرها الخادم بصلاحيات مستقلة."
                    : "Job summary, timeline, notes, and audit information remain unavailable until the server exposes independently authorized projections."}
                </p>
              </section>
              <label>
                {ar ? "تغيير الحالة" : "Change status"}
                <select
                  defaultValue={state.application.status}
                  disabled={
                    !state.canChangeStatus || onChangeStatus === undefined
                  }
                  onChange={(event) => {
                    const status = applicationStatuses.find(
                      (candidate) => candidate === event.currentTarget.value,
                    );
                    if (
                      status !== undefined &&
                      status !== state.application.status &&
                      window.confirm(
                        ar ? "تأكيد تغيير الحالة؟" : "Confirm status change?",
                      )
                    ) {
                      void onChangeStatus?.(status);
                    }
                  }}
                >
                  {applicationStatuses.map((status) => (
                    <option key={status} value={status}>
                      {status}
                    </option>
                  ))}
                </select>
              </label>
            </>
          ) : (
            <p>
              {ar
                ? "لا يتم تحميل بيانات المتقدم حتى اكتمال عقد الجلسة وتفعيل الوحدة."
                : "Applicant detail is not loaded until the session contract and module activation are complete."}
            </p>
          )}
        </section>
        <aside
          className="application-detail-contract"
          aria-label={ar ? "حالة عقد الخصوصية" : "Privacy contract status"}
        >
          <h2>{ar ? "حالة التفعيل" : "Activation status"}</h2>
          <p>{ar ? "موقوفة بأمان" : "Safely disabled"}</p>
        </aside>
      </div>
    </section>
  );
}

function message(kind: ApplicationDetailState["kind"], ar: boolean) {
  const messages = {
    loading: ["جارٍ تحميل الطلب", "Loading application"],
    empty: ["لا توجد بيانات", "No application detail"],
    "filtered-empty": ["لا توجد نتيجة مطابقة", "No matching application"],
    "permission-limited": [
      "الوصول غير متاح",
      "Application access is unavailable",
    ],
    validation: ["تعذر التحقق من الطلب", "Application validation failed"],
    conflict: ["تغير الطلب على الخادم", "Application changed on the server"],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": [
      "خدمة التوظيف غير متاحة",
      "Recruitment service is unavailable",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["تفاصيل الطلب غير متاحة", "Application Detail is unavailable"],
    submitting: ["جارٍ تحديث الطلب", "Updating application"],
    "not-found": ["الصفحة غير متاحة", "Page unavailable"],
    success: ["بيانات المتقدم", "Applicant information"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function isErrorState(kind: ApplicationDetailState["kind"]) {
  return [
    "validation",
    "conflict",
    "rate-limited",
    "integration-error",
    "offline",
    "not-found",
  ].includes(kind);
}

export default ApplicationDetailPage;
