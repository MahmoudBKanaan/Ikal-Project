import { useState } from "react";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import { formatMoney, parseMoney } from "@shared/api/adapters/money";
import {
  formatRiyadhInstant,
  parseUtcInstant,
} from "@shared/api/adapters/date-time";
import type {
  ReportDefinitionViewModel,
  ReportParameters,
  ReportResultViewModel,
  ReportsState,
} from "./model";

export function ReportsPage({
  locale,
  scope,
  state = { kind: "disabled" },
  onRun,
  onExport,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: ReportsState;
  readonly onRun?: (code: string, parameters: ReportParameters) => void;
  readonly onExport?: (code: string, parameters: ReportParameters) => void;
}) {
  const ar = locale === "ar";
  const definitions = state.kind === "success" ? state.definitions : [];
  const [selectedCode, setSelectedCode] = useState("");
  const [dateFrom, setDateFrom] = useState("");
  const [dateTo, setDateTo] = useState("");
  const selected =
    definitions.find((item) => item.code === selectedCode) ??
    definitions[0] ??
    null;
  const parameters = { dateFrom, dateTo };
  return (
    <section aria-labelledby="reports-title" className="reports-page">
      <PageMeta
        breadcrumbs={ar ? ["الرئيسية", "التقارير"] : ["Home", "Reports"]}
        title={ar ? "التقارير" : "Reports"}
      />
      <h1 id="reports-title">{ar ? "التقارير" : "Reports"}</h1>
      <p>
        {ar
          ? "تعريفات ونتائج مجمعة من الخادم ضمن الصلاحية والنطاق النشط."
          : "Server-defined aggregate reports filtered by effective permission and active scope."}
      </p>
      {state.kind === "success" ? (
        definitions.length === 0 ? (
          <p role="status">
            {ar
              ? "لا توجد تقارير متاحة لهذا النطاق."
              : "No reports are available for this scope."}
          </p>
        ) : (
          <>
            <label className="md-select-control">
              <span className="visually-hidden">
                {ar ? "التقرير" : "Report"}
              </span>
              <select
                aria-label={ar ? "التقرير" : "Report"}
                value={selected?.code ?? ""}
                onChange={(event) => {
                  setSelectedCode(event.target.value);
                }}
              >
                <option disabled value="">
                  {ar ? "التقرير" : "Report"}
                </option>
                {definitions.map((definition) => (
                  <option key={definition.code} value={definition.code}>
                    {ar ? definition.nameAr : definition.nameEn}
                  </option>
                ))}
              </select>
            </label>
            {selected ? (
              <ReportForm
                definition={selected}
                locale={locale}
                scope={scope}
                dateFrom={dateFrom}
                dateTo={dateTo}
                onDateFrom={setDateFrom}
                onDateTo={setDateTo}
                onRun={
                  onRun
                    ? () => {
                        onRun(selected.code, parameters);
                      }
                    : undefined
                }
                onExport={
                  onExport
                    ? () => {
                        onExport(selected.code, parameters);
                      }
                    : undefined
                }
              />
            ) : null}
            {state.result ? (
              <ReportResult locale={locale} result={state.result} />
            ) : (
              <p role="status">
                {ar
                  ? "اختر المعلمات ثم شغّل التقرير."
                  : "Choose parameters and run the report."}
              </p>
            )}
          </>
        )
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

function ReportForm(props: {
  readonly definition: ReportDefinitionViewModel;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly dateFrom: string;
  readonly dateTo: string;
  readonly onDateFrom: (value: string) => void;
  readonly onDateTo: (value: string) => void;
  readonly onRun?: (() => void) | undefined;
  readonly onExport?: (() => void) | undefined;
}) {
  const ar = props.locale === "ar";
  return (
    <form
      className="reports-filters"
      onSubmit={(event) => {
        event.preventDefault();
        props.onRun?.();
      }}
    >
      {props.definition.parameters.map((parameter) =>
        parameter.type === "DATE" ? (
          <label key={parameter.key}>
            {ar ? parameter.labelAr : parameter.labelEn}
            <input
              type="date"
              required={parameter.required}
              value={
                parameter.key === "dateFrom" ? props.dateFrom : props.dateTo
              }
              onChange={(event) => {
                (parameter.key === "dateFrom"
                  ? props.onDateFrom
                  : props.onDateTo)(event.target.value);
              }}
            />
          </label>
        ) : (
          <p key={parameter.key}>
            {ar ? parameter.labelAr : parameter.labelEn}:{" "}
            <bdi>{scopeLabel(props.scope, parameter.key, ar)}</bdi>
          </p>
        ),
      )}
      <p>
        {ar ? "الفئة" : "Category"}: {props.definition.category}
      </p>
      <button disabled={!props.onRun} type="submit">
        {ar ? "تشغيل" : "Run"}
      </button>
      <button disabled={!props.onExport} onClick={props.onExport} type="button">
        {ar ? "تصدير مجمّع" : "Export aggregates"}
      </button>
      <small>
        {ar
          ? `الحد الأقصى للتصدير ${props.definition.maximumExportRows} صفًا مجمعًا.`
          : `Export is bounded to ${props.definition.maximumExportRows} aggregate rows.`}
      </small>
    </form>
  );
}

function ReportResult({
  locale,
  result,
}: {
  readonly locale: "ar" | "en";
  readonly result: ReportResultViewModel;
}) {
  const ar = locale === "ar";
  return (
    <section aria-labelledby="report-result-title">
      <h2 id="report-result-title">{ar ? "نتيجة التقرير" : "Report result"}</h2>
      <p>
        {ar ? "تم الإنشاء" : "Generated"}:{" "}
        {formatRiyadhInstant(parseUtcInstant(result.generatedAt), locale)}
      </p>
      <div className="report-result-cards">
        {result.cards.map((card) => (
          <article key={card.key}>
            <h3>{ar ? card.labelAr : card.labelEn}</h3>
            <p>
              {card.valueType === "MONEY" && card.currency ? (
                formatMoney(
                  parseMoney({ amount: card.value, currency: card.currency }),
                  locale,
                )
              ) : (
                <bdi>{card.value}</bdi>
              )}
            </p>
          </article>
        ))}
      </div>
      {result.series.map((series) => {
        const maximum = Math.max(
          1,
          ...series.points.map((point) => Number(point.value)),
        );
        return (
          <figure aria-labelledby={`series-${series.key}`} key={series.key}>
            <figcaption id={`series-${series.key}`}>
              {ar ? series.labelAr : series.labelEn}
            </figcaption>
            <ul>
              {series.points.map((point) => (
                <li key={point.label}>
                  <span>{point.label}</span>{" "}
                  <meter max={maximum} value={Number(point.value)} />{" "}
                  <bdi>{point.value}</bdi>
                </li>
              ))}
            </ul>
          </figure>
        );
      })}
      <div className="report-table-region">
        <table>
          <caption>
            {ar
              ? "البديل الجدولي الكامل للرسم"
              : "Complete tabular chart alternative"}
          </caption>
          <thead>
            <tr>
              {result.table.columns.map((column) => (
                <th key={column}>{column}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {result.table.rows.map((row, index) => (
              <tr key={index}>
                {result.table.columns.map((column) => (
                  <td key={column}>
                    <bdi>{row[column]}</bdi>
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {result.table.truncated ? (
        <p role="status">
          {ar
            ? "تم تقييد النتيجة؛ استخدم عوامل تصفية أضيق."
            : "Result was bounded; use narrower parameters."}
        </p>
      ) : null}
      <nav aria-label={ar ? "روابط التفاصيل" : "Report drill-downs"}>
        {result.drillDowns.map((link) => (
          <SpaLink href={link.path} key={link.path}>
            {ar ? link.labelAr : link.labelEn}
          </SpaLink>
        ))}
      </nav>
    </section>
  );
}
function scopeLabel(scope: CurrentScope, key: string, ar: boolean) {
  const value =
    key === "legalEntityId"
      ? scope.legalEntity
      : key === "brandId"
        ? scope.brand
        : key === "outletId"
          ? scope.outlet
          : key === "kitchenId"
            ? scope.kitchen
            : null;
  return value?.label ?? (ar ? "غير محدد" : "Not selected");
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
    disabled: ["وحدة التقارير غير مفعّلة", "Reports are disabled"],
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
