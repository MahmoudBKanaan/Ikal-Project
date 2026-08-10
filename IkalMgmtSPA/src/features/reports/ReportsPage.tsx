import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import type { ReportsState } from "./model";
import { useState } from "react";

const reportSections = [
  ["orders", "الطلبات", "Orders"],
  ["complaints", "الشكاوى", "Complaints"],
  ["recruitment", "التوظيف", "Recruitment"],
  ["hr", "الموارد البشرية", "Human resources"],
  ["security", "الأمان", "Security"],
] as const;

export function ReportsPage({
  locale,
  scope,
  state = { kind: "disabled" },
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: ReportsState;
}) {
  const ar = locale === "ar";
  const [dateFrom, setDateFrom] = useState("");
  const [dateTo, setDateTo] = useState("");
  return (
    <section aria-labelledby="reports-title" className="reports-page">
      <PageMeta
        breadcrumbs={ar ? ["الرئيسية", "التقارير"] : ["Home", "Reports"]}
        title={ar ? "التقارير" : "Reports"}
      />
      <h1 id="reports-title">{ar ? "التقارير" : "Reports"}</h1>
      <form
        className="reports-filters"
        onSubmit={(event) => {
          event.preventDefault();
        }}
      >
        <label>
          {ar ? "من تاريخ" : "Date from"}
          <input
            disabled
            onChange={(event) => {
              setDateFrom(event.target.value);
            }}
            type="date"
            value={dateFrom}
          />
        </label>
        <label>
          {ar ? "إلى تاريخ" : "Date to"}
          <input
            disabled
            onChange={(event) => {
              setDateTo(event.target.value);
            }}
            type="date"
            value={dateTo}
          />
        </label>
        <p>
          {ar ? "النطاق النشط" : "Active scope"}:{" "}
          <bdi>
            {scope.kitchen?.label ??
              scope.outlet?.label ??
              scope.brand?.label ??
              scope.legalEntity?.label ??
              scope.company?.label ??
              (ar ? "غير محدد" : "Not selected")}
          </bdi>
        </p>
        <button disabled type="submit">
          {ar ? "تطبيق" : "Apply"}
        </button>
        <button disabled type="button">
          {ar ? "تصدير" : "Export"}
        </button>
      </form>
      {state.kind === "success" ? (
        <>
          <p role="status">
            {ar
              ? "لم يُرجع عقد معتمد أي أقسام تقارير."
              : "No report sections were returned by an approved contract."}
          </p>
          <div className="reports-grid">
            {reportSections.map(([id, arabic, english]) => (
              <article aria-labelledby={`report-${id}`} key={id}>
                <h2 id={`report-${id}`}>{ar ? arabic : english}</h2>
                <p>
                  {ar
                    ? "غير متاح حتى اعتماد عقد الخادم"
                    : "Unavailable until the server contract is approved"}
                </p>
                <dl aria-label={ar ? "ملخص نصي" : "Text summary"}>
                  <dt>{ar ? "مؤشرات الأداء" : "KPIs"}</dt>
                  <dd>{ar ? "غير متاحة" : "Unavailable"}</dd>
                  <dt>{ar ? "الرسم البياني" : "Chart"}</dt>
                  <dd>
                    {ar
                      ? "غير معروض دون سلسلة بيانات من الخادم وبديل جدولي"
                      : "Not shown without a server data series and table alternative"}
                  </dd>
                  <dt>{ar ? "التفاصيل" : "Drill-down"}</dt>
                  <dd>{ar ? "غير متاحة" : "Unavailable"}</dd>
                </dl>
              </article>
            ))}
          </div>
        </>
      ) : (
        <p
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          aria-live="polite"
          role={isError(state.kind) ? "alert" : "status"}
        >
          {stateMessage(state.kind, ar)}
        </p>
      )}
    </section>
  );
}

function stateMessage(
  kind: Exclude<ReportsState["kind"], "success">,
  ar: boolean,
) {
  const messages = {
    loading: ["جارٍ تحميل التقارير", "Loading reports"],
    empty: ["لا توجد تقارير", "No reports"],
    "filtered-empty": ["لا توجد نتائج مطابقة", "No matching reports"],
    "permission-limited": ["الوصول غير متاح", "Access is unavailable"],
    "not-found": ["الصفحة غير متاحة", "Page unavailable"],
    validation: [
      "تعذر التحقق من عوامل التصفية",
      "The filters could not be validated",
    ],
    conflict: ["تغيرت البيانات على الخادم", "The server data has changed"],
    "stale-version": ["البيانات المعروضة قديمة", "The displayed data is stale"],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": [
      "خدمة التقارير غير متاحة",
      "The reports service is unavailable",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: [
      "عقود التقارير والصلاحيات غير مفعّلة بعد",
      "Report contracts and permissions are not activated",
    ],
    submitting: ["جارٍ إرسال الطلب", "Submitting request"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function isError(kind: Exclude<ReportsState["kind"], "success">) {
  return [
    "not-found",
    "validation",
    "conflict",
    "stale-version",
    "rate-limited",
    "integration-error",
    "offline",
  ].includes(kind);
}

export default ReportsPage;
