import { useMemo, useState } from "react";
import { Link } from "react-router-dom";
import { PageMeta } from "@shared/ui/PageMeta";
import { formatCurrencyAmount } from "@shared/api/adapters/money";
import type { UploadLifecycleState } from "@shared/files/upload-flow";
import type { WasteDraftInput } from "./api";
import type { WasteEventView, WasteWorkspace } from "./model";

export type WasteView = "queue" | "detail" | "editor";

export function WastePage(props: {
  readonly locale: "ar" | "en";
  readonly view: WasteView;
  readonly workspace: WasteWorkspace;
  readonly submitting: boolean;
  readonly error: string | null;
  readonly onSave: (input: WasteDraftInput) => void;
  readonly onApprove: (event: WasteEventView) => void;
  readonly onReject: (event: WasteEventView) => void;
  readonly onEvidenceUpload: (
    file: File,
    onState: (state: UploadLifecycleState) => void,
  ) => Promise<string>;
}) {
  const ar = props.locale === "ar";
  const selected = props.workspace.selected;
  const title = ar ? "إدارة الهدر" : "Waste management";
  return (
    <section aria-labelledby="waste-title">
      <PageMeta
        breadcrumbs={
          ar ? ["الرئيسية", "المخزون", "الهدر"] : ["Home", "Inventory", "Waste"]
        }
        title={title}
      />
      <h1 id="waste-title">{title}</h1>
      {props.error ? <p role="alert">{props.error}</p> : null}
      {props.view === "queue" ? (
        <WasteQueue locale={props.locale} workspace={props.workspace} />
      ) : props.view === "editor" ? (
        <WasteEditor {...props} event={selected} />
      ) : selected === null ? (
        <p role="alert">
          {ar ? "سجل الهدر غير متاح." : "Waste event is unavailable."}
        </p>
      ) : (
        <WasteDetail
          event={selected}
          locale={props.locale}
          workspace={props.workspace}
          submitting={props.submitting}
          onApprove={props.onApprove}
          onReject={props.onReject}
        />
      )}
    </section>
  );
}

function WasteQueue({
  locale,
  workspace,
}: {
  readonly locale: "ar" | "en";
  readonly workspace: WasteWorkspace;
}) {
  const ar = locale === "ar";
  return (
    <section aria-labelledby="waste-queue-title">
      <div>
        <h2 id="waste-queue-title">{ar ? "قائمة الهدر" : "Waste queue"}</h2>
        <Link to="/inventory/waste/new">
          {ar ? "تسجيل هدر" : "Record waste"}
        </Link>
      </div>
      {workspace.events.length === 0 ? (
        <p>{ar ? "لا توجد أحداث هدر." : "No waste events."}</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>{ar ? "الحالة" : "Status"}</th>
              <th>{ar ? "الصنف" : "Item"}</th>
              <th>{ar ? "الموقع" : "Location"}</th>
              <th>{ar ? "الكمية" : "Quantity"}</th>
              <th>{ar ? "التكلفة" : "Cost"}</th>
              <th>{ar ? "التفاصيل" : "Details"}</th>
            </tr>
          </thead>
          <tbody>
            {workspace.events.map((event) => (
              <tr key={event.id}>
                <td>{event.status}</td>
                <td>{lookupItem(workspace, event.itemId, ar)}</td>
                <td>{lookupLocation(workspace, event.locationId, ar)}</td>
                <td>
                  <bdi>{event.quantity}</bdi>
                </td>
                <td>
                  <bdi>
                    {formatCurrencyAmount(
                      event.totalCost,
                      event.currency,
                      locale,
                    )}
                  </bdi>
                </td>
                <td>
                  <Link to={`/inventory/waste/${event.id}`}>
                    {ar ? "فتح" : "Open"}
                  </Link>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}

function WasteDetail(props: {
  readonly locale: "ar" | "en";
  readonly event: WasteEventView;
  readonly workspace: WasteWorkspace;
  readonly submitting: boolean;
  readonly onApprove: (event: WasteEventView) => void;
  readonly onReject: (event: WasteEventView) => void;
}) {
  const ar = props.locale === "ar";
  const event = props.event;
  return (
    <article aria-labelledby="waste-detail-title">
      <h2 id="waste-detail-title">
        {ar ? "تفاصيل حدث الهدر" : "Waste event detail"}
      </h2>
      <dl>
        <dt>{ar ? "الحالة" : "Status"}</dt>
        <dd>{event.status}</dd>
        <dt>{ar ? "الصنف" : "Item"}</dt>
        <dd>{lookupItem(props.workspace, event.itemId, ar)}</dd>
        <dt>{ar ? "الموقع" : "Location"}</dt>
        <dd>{lookupLocation(props.workspace, event.locationId, ar)}</dd>
        <dt>{ar ? "الدفعة" : "Lot"}</dt>
        <dd>{lookupLot(props.workspace, event.lotId) ?? "—"}</dd>
        <dt>{ar ? "الكمية" : "Quantity"}</dt>
        <dd>
          <bdi>{event.quantity}</bdi>
        </dd>
        <dt>{ar ? "السبب" : "Reason"}</dt>
        <dd>
          <bdi>{event.reasonCode}</bdi>
          {event.reasonNotes ? ` — ${event.reasonNotes}` : ""}
        </dd>
        <dt>{ar ? "التكلفة" : "Cost"}</dt>
        <dd>
          <bdi>
            {formatCurrencyAmount(
              event.totalCost,
              event.currency,
              props.locale,
            )}
          </bdi>
        </dd>
        <dt>{ar ? "دليل نظيف" : "Clean evidence"}</dt>
        <dd>
          {event.evidenceFileId ? <bdi>{event.evidenceFileId}</bdi> : "—"}
        </dd>
        <dt>{ar ? "حركة المخزون" : "Stock movement"}</dt>
        <dd>
          {event.stockMovementId ? <bdi>{event.stockMovementId}</bdi> : "—"}
        </dd>
      </dl>
      {event.allowedActions.includes("UPDATE") ? (
        <Link to={`/inventory/waste/${event.id}/edit`}>
          {ar ? "تعديل المسودة" : "Edit draft"}
        </Link>
      ) : null}
      {event.allowedActions.includes("APPROVE") ? (
        <button
          disabled={props.submitting}
          onClick={() => {
            props.onApprove(event);
          }}
          type="button"
        >
          {ar ? "اعتماد ونشر حركة المخزون" : "Approve and post stock movement"}
        </button>
      ) : null}
      {event.allowedActions.includes("REJECT") ? (
        <button
          disabled={props.submitting}
          onClick={() => {
            props.onReject(event);
          }}
          type="button"
        >
          {ar ? "رفض" : "Reject"}
        </button>
      ) : null}
    </article>
  );
}

function WasteEditor(
  props: Parameters<typeof WastePage>[0] & {
    readonly event: WasteEventView | null;
  },
) {
  const ar = props.locale === "ar";
  const event = props.event;
  const firstItem =
    props.workspace.items.find((item) => item.status === "ACTIVE")?.id ?? "";
  const firstLocation =
    props.workspace.locations.find((location) => location.status === "ACTIVE")
      ?.id ?? "";
  const [itemId, setItemId] = useState(event?.itemId ?? firstItem);
  const [locationId, setLocationId] = useState(
    event?.locationId ?? firstLocation,
  );
  const [lotId, setLotId] = useState(event?.lotId ?? "");
  const [quantity, setQuantity] = useState(event?.quantity ?? "");
  const [reasonCode, setReasonCode] = useState(event?.reasonCode ?? "SPOILAGE");
  const [reasonNotes, setReasonNotes] = useState(event?.reasonNotes ?? "");
  const [unitCost, setUnitCost] = useState(event?.unitCost ?? "0.0000");
  const [evidenceFileId, setEvidenceFileId] = useState(
    event?.evidenceFileId ?? "",
  );
  const [uploadState, setUploadState] = useState<UploadLifecycleState | null>(
    null,
  );
  const occurredAt = event?.occurredAt ?? new Date().toISOString();
  const lots = useMemo(
    () =>
      props.workspace.lots.filter(
        (lot) => lot.itemId === itemId && lot.status === "ACTIVE",
      ),
    [props.workspace.lots, itemId],
  );
  const valid =
    itemId !== "" &&
    locationId !== "" &&
    // Inputs are length-bounded and both expressions are fully anchored.
    // eslint-disable-next-line security/detect-unsafe-regex
    /^(?:0|[1-9]\d*)(?:\.\d{1,4})?$/u.test(quantity) &&
    Number(quantity) > 0 &&
    // eslint-disable-next-line security/detect-unsafe-regex
    /^(?:0|[1-9]\d*)(?:\.\d{1,4})?$/u.test(unitCost);
  return (
    <form
      onSubmit={(submit) => {
        submit.preventDefault();
        if (valid)
          props.onSave({
            itemId,
            locationId,
            lotId: lotId || null,
            quantity,
            reasonCode,
            reasonNotes,
            unitCost,
            currency: "SAR",
            evidenceFileId: evidenceFileId || null,
            occurredAt,
          });
      }}
    >
      <h2>
        {event
          ? ar
            ? "تعديل مسودة الهدر"
            : "Edit waste draft"
          : ar
            ? "تسجيل هدر"
            : "Record waste"}
      </h2>
      <label>
        {ar ? "الصنف" : "Item"}
        <select
          required
          value={itemId}
          onChange={(change) => {
            setItemId(change.target.value);
            setLotId("");
          }}
        >
          <option value="">{ar ? "اختر" : "Select"}</option>
          {props.workspace.items
            .filter((item) => item.status === "ACTIVE")
            .map((item) => (
              <option key={item.id} value={item.id}>
                {ar ? item.nameAr : item.nameEn} — {item.code}
              </option>
            ))}
        </select>
      </label>
      <label>
        {ar ? "الموقع" : "Location"}
        <select
          required
          value={locationId}
          onChange={(change) => {
            setLocationId(change.target.value);
          }}
        >
          <option value="">{ar ? "اختر" : "Select"}</option>
          {props.workspace.locations
            .filter((location) => location.status === "ACTIVE")
            .map((location) => (
              <option key={location.id} value={location.id}>
                {ar ? location.nameAr : location.nameEn} — {location.code}
              </option>
            ))}
        </select>
      </label>
      <label>
        {ar ? "الدفعة" : "Lot"}
        <select
          value={lotId}
          onChange={(change) => {
            setLotId(change.target.value);
          }}
        >
          <option value="">{ar ? "بدون دفعة" : "No lot"}</option>
          {lots.map((lot) => (
            <option key={lot.id} value={lot.id}>
              {lot.lotNumber}
            </option>
          ))}
        </select>
      </label>
      <label>
        {ar ? "الكمية" : "Quantity"}
        <input
          required
          inputMode="decimal"
          value={quantity}
          onChange={(change) => {
            setQuantity(change.target.value);
          }}
        />
      </label>
      <label>
        {ar ? "رمز السبب" : "Reason code"}
        <input
          required
          maxLength={100}
          value={reasonCode}
          onChange={(change) => {
            setReasonCode(change.target.value);
          }}
        />
      </label>
      <label>
        {ar ? "ملاحظات السبب" : "Reason notes"}
        <textarea
          maxLength={2000}
          value={reasonNotes}
          onChange={(change) => {
            setReasonNotes(change.target.value);
          }}
        />
      </label>
      <label>
        {ar ? "تكلفة الوحدة" : "Unit cost"}
        <input
          required
          inputMode="decimal"
          value={unitCost}
          onChange={(change) => {
            setUnitCost(change.target.value);
          }}
        />
      </label>
      <label>
        {ar ? "دليل الهدر" : "Waste evidence"}
        <input
          type="file"
          accept="image/*,application/pdf"
          onChange={(change) => {
            const file = change.currentTarget.files?.[0];
            if (file)
              void props
                .onEvidenceUpload(file, setUploadState)
                .then(setEvidenceFileId);
          }}
        />
      </label>
      {uploadState ? (
        <p aria-live="polite">
          {ar ? "حالة الملف" : "File status"}: {uploadState.phase}
        </p>
      ) : null}
      {evidenceFileId ? (
        <p>
          {ar ? "ملف CLEAN مرفق" : "CLEAN evidence attached"}:{" "}
          <bdi>{evidenceFileId}</bdi>
        </p>
      ) : null}
      <button
        disabled={
          !valid ||
          props.submitting ||
          (uploadState !== null && uploadState.phase !== "active")
        }
        type="submit"
      >
        {ar ? "حفظ المسودة" : "Save draft"}
      </button>
    </form>
  );
}

function lookupItem(workspace: WasteWorkspace, id: string, ar: boolean) {
  const item = workspace.items.find((candidate) => candidate.id === id);
  return item ? (ar ? item.nameAr : item.nameEn) : id;
}
function lookupLocation(workspace: WasteWorkspace, id: string, ar: boolean) {
  const location = workspace.locations.find((candidate) => candidate.id === id);
  return location ? (ar ? location.nameAr : location.nameEn) : id;
}
function lookupLot(workspace: WasteWorkspace, id: string | null) {
  return id === null
    ? null
    : (workspace.lots.find((lot) => lot.id === id)?.lotNumber ?? id);
}

export default WastePage;
