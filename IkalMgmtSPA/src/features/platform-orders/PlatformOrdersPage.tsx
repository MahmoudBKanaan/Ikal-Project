import type {
  PlatformOrderDetail,
  PlatformOrderSummary,
  PlatformOrderView,
} from "./model";
import { operationalValueLabel } from "@shared/localization/operational-value-label";

export function PlatformOrdersPage({
  locale,
  view,
  data,
  rawAuthorized,
  submitting,
  onAction,
}: {
  readonly locale: "ar" | "en";
  readonly view: PlatformOrderView;
  readonly data: readonly PlatformOrderSummary[] | PlatformOrderDetail;
  readonly rawAuthorized: boolean;
  readonly submitting: boolean;
  readonly onAction: (action: "map" | "reprocess") => Promise<void>;
}) {
  const ar = locale === "ar";
  return (
    <section className="management-workspace">
      <header>
        <p>{ar ? "IFM-48 · طلبات المنصات" : "IFM-48 · Platform orders"}</p>
        <h1>{heading(view, ar)}</h1>
        <p>
          {ar
            ? "قائمة تشغيل مقيدة؛ لا يمكن تعديل حمولة المزود أو حذفها."
            : "Restricted operations queue. Provider payloads cannot be edited or deleted."}
        </p>
      </header>
      <nav aria-label={ar ? "مسارات طلبات المنصات" : "Platform order routes"}>
        <a href="/platform-orders">{ar ? "قائمة الانتظار" : "Queue"}</a>
      </nav>
      {view === "queue" ? (
        <article
          className="md-card"
          data-testid="platform-orders-development-card"
        >
          <h2>{ar ? "قيد التطوير" : "Under development"}</h2>
          <p>
            {ar
              ? "هذه الميزة قيد التطوير حالياً وستكون متاحة قريباً."
              : "This feature is currently under development and will be available soon."}
          </p>
        </article>
      ) : Array.isArray(data) ? (
        <Queue values={data} ar={ar} />
      ) : (
        <Detail
          value={data as PlatformOrderDetail}
          view={view}
          ar={ar}
          rawAuthorized={rawAuthorized}
          submitting={submitting}
          onAction={onAction}
        />
      )}
    </section>
  );
}

function Queue({
  values,
  ar,
}: {
  values: readonly PlatformOrderSummary[];
  ar: boolean;
}) {
  return (
    <section>
      <h2>{ar ? "أحداث المزود" : "Provider event queue"}</h2>
      <table>
        <thead>
          <tr>
            <th>{ar ? "المزود" : "Provider"}</th>
            <th>{ar ? "الطلب الخارجي" : "External order"}</th>
            <th>{ar ? "الحدث / التسلسل" : "Event / sequence"}</th>
            <th>{ar ? "الترتيب" : "Disposition"}</th>
            <th>{ar ? "المعالجة" : "Processing"}</th>
            <th>{ar ? "التفاصيل" : "Detail"}</th>
          </tr>
        </thead>
        <tbody>
          {values.map((value) => (
            <tr key={value.id}>
              <td>{value.providerCode}</td>
              <td>{value.externalOrderId}</td>
              <td>
                {value.externalEventId} / {value.eventSequence ?? "—"}
              </td>
              <td>{value.eventDisposition}</td>
              <td>
                {operationalValueLabel(value.status, ar)} ·{" "}
                {value.processingAttemptCount.toString()}
              </td>
              <td>
                <a href={`/platform-orders/${value.id}`}>
                  {ar ? "فتح" : "Open"}
                </a>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  );
}

function Detail({
  value,
  view,
  ar,
  rawAuthorized,
  submitting,
  onAction,
}: {
  value: PlatformOrderDetail;
  view: PlatformOrderView;
  ar: boolean;
  rawAuthorized: boolean;
  submitting: boolean;
  onAction: (action: "map" | "reprocess") => Promise<void>;
}) {
  const summary = value.summary;
  const anomaly = summary.eventDisposition !== "ACCEPTED";
  const canMap =
    summary.status === "RECEIVED" && value.mappingValidation.valid && !anomaly;
  const canReprocess =
    summary.status === "FAILED" && value.mappingValidation.valid && !anomaly;
  return (
    <section>
      <h2>
        {summary.providerCode} · {summary.externalOrderId}
      </h2>
      <dl>
        <dt>{ar ? "معرف الحدث" : "External event ID"}</dt>
        <dd>{summary.externalEventId}</dd>
        <dt>{ar ? "التسلسل" : "Sequence"}</dt>
        <dd>{summary.eventSequence ?? "—"}</dd>
        <dt>{ar ? "وقت المزود" : "Provider occurred"}</dt>
        <dd>{summary.providerOccurredAt ?? "—"}</dd>
        <dt>{ar ? "وقت الاستلام" : "Received"}</dt>
        <dd>{summary.createdAt}</dd>
        <dt>{ar ? "التصنيف" : "Disposition"}</dt>
        <dd>{summary.eventDisposition}</dd>
        <dt>{ar ? "الحالة" : "Status"}</dt>
        <dd>{operationalValueLabel(summary.status, ar)}</dd>
        <dt>{ar ? "رمز الفشل" : "Failure code"}</dt>
        <dd>{summary.failureCode ?? "—"}</dd>
        <dt>{ar ? "آخر خطأ" : "Last error"}</dt>
        <dd>{value.lastError ?? "—"}</dd>
      </dl>
      {anomaly ? (
        <p role="alert">
          {summary.eventDisposition === "OUT_OF_ORDER"
            ? ar
              ? "الحدث خارج الترتيب؛ محفوظ للتدقيق ولا يمكن معالجته."
              : "Out-of-order event: retained for audit and not reprocessable."
            : ar
              ? "معرف الطلب الخارجي مكرر؛ الطلب الأصلي فقط قابل للمعالجة."
              : "Duplicate external order ID: only the original event may be processed."}
        </p>
      ) : null}
      <h3>{ar ? "التحقق من الربط" : "Mapping validation"}</h3>
      <p role={value.mappingValidation.valid ? "status" : "alert"}>
        {value.mappingValidation.valid
          ? `${ar ? "صالح" : "Valid"}: ${value.mappingValidation.itemCount.toString()} ${ar ? "عناصر" : "items"}`
          : (value.mappingValidation.issue ??
            (ar ? "ربط غير صالح" : "Invalid mapping"))}
      </p>
      {view === "detail" ? (
        <p>
          <a href={`/platform-orders/${summary.id}/map`}>
            {ar ? "فحص الربط" : "Map"}
          </a>
          {" · "}
          <a href={`/platform-orders/${summary.id}/reprocess`}>
            {ar ? "إعادة المعالجة" : "Reprocess"}
          </a>
        </p>
      ) : null}
      {view === "map" ? (
        <button
          disabled={!canMap || submitting}
          onClick={() => {
            void onAction("map");
          }}
        >
          {ar ? "تحويل إلى طلب موثوق" : "Map to authoritative order"}
        </button>
      ) : null}
      {view === "reprocess" ? (
        <button
          disabled={!canReprocess || submitting}
          onClick={() => {
            void onAction("reprocess");
          }}
        >
          {ar ? "إعادة المعالجة صراحة" : "Explicitly reprocess"}
        </button>
      ) : null}
      <h3>{ar ? "الحمولة الأصلية" : "Raw provider payload"}</h3>
      {rawAuthorized && value.rawPayloadAuthorized ? (
        <pre>{JSON.stringify(value.rawPayload, null, 2)}</pre>
      ) : (
        <p>
          {ar
            ? "تتطلب صلاحية مقيدة إضافية."
            : "Additional restricted raw-payload permission required."}
        </p>
      )}
    </section>
  );
}

function heading(view: PlatformOrderView, ar: boolean) {
  const values = {
    queue: ["قائمة طلبات المنصات", "Platform order queue"],
    detail: ["تفاصيل حدث المنصة", "Platform order detail"],
    map: ["التحقق والتحويل", "Validate and map"],
    reprocess: ["إعادة المعالجة", "Reprocess platform order"],
  } as const;
  return values[view][ar ? 0 : 1];
}
