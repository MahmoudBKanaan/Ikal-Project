import { useState, type SyntheticEvent } from "react";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import { toText } from "@shared/api/adapters/value-coercion";
import { PageMeta } from "@shared/ui/PageMeta";
import type {
  InventorySection,
  InventoryViewModel,
  StockCountView,
} from "./model";
import type { AdjustmentInput, TransferInput } from "./api";

const sections: readonly InventorySection[] = [
  "items",
  "locations",
  "lots",
  "balances",
  "movements",
  "counts",
];

export function InventoryPage({
  locale,
  data,
  section,
  canManage,
  submitting,
  onSectionChange,
  onAdjust,
  onTransfer,
  onStartCount,
  onRecordCount,
  onCompleteCount,
}: {
  readonly locale: "ar" | "en";
  readonly data: InventoryViewModel;
  readonly section: InventorySection;
  readonly canManage: boolean;
  readonly submitting: boolean;
  readonly onSectionChange: (section: InventorySection) => void;
  readonly onAdjust: (input: AdjustmentInput) => Promise<void>;
  readonly onTransfer: (input: TransferInput) => Promise<void>;
  readonly onStartCount: (locationId: string) => Promise<void>;
  readonly onRecordCount: (
    countId: string,
    input: { itemId: string; lotId: string | null; countedQuantity: string },
  ) => Promise<void>;
  readonly onCompleteCount: (countId: string) => Promise<void>;
}) {
  const ar = locale === "ar";
  return (
    <section aria-labelledby="inventory-title" className="inventory-page">
      <PageMeta
        breadcrumbs={ar ? ["الرئيسية", "المخزون"] : ["Home", "Inventory"]}
        title={ar ? "المخزون" : "Inventory"}
      />
      <header>
        <h1 id="inventory-title">{ar ? "المخزون" : "Inventory"}</h1>
        <p>
          {ar
            ? "الأرصدة محسوبة من حركات غير قابلة للتعديل ولا يمكن تحريرها مباشرة."
            : "Balances are calculated from immutable movements and cannot be edited directly."}
        </p>
      </header>
      <div
        aria-label={ar ? "أقسام المخزون" : "Inventory sections"}
        role="tablist"
      >
        {sections.map((value) => (
          <button
            aria-selected={section === value}
            key={value}
            onClick={() => {
              onSectionChange(value);
            }}
            role="tab"
            type="button"
          >
            {sectionLabel(value, ar)}
          </button>
        ))}
      </div>
      <div aria-live="polite" aria-busy={submitting} role="tabpanel">
        {section === "items" ? <Items data={data} ar={ar} /> : null}
        {section === "locations" ? <Locations data={data} ar={ar} /> : null}
        {section === "lots" ? <Lots data={data} ar={ar} /> : null}
        {section === "balances" ? <Balances data={data} ar={ar} /> : null}
        {section === "movements" ? (
          <>
            {canManage ? (
              <MovementActions
                ar={ar}
                data={data}
                disabled={submitting}
                onAdjust={onAdjust}
                onTransfer={onTransfer}
              />
            ) : null}
            <Movements data={data} ar={ar} locale={locale} />
          </>
        ) : null}
        {section === "counts" ? (
          <Counts
            ar={ar}
            canManage={canManage}
            data={data}
            disabled={submitting}
            locale={locale}
            onComplete={onCompleteCount}
            onRecord={onRecordCount}
            onStart={onStartCount}
          />
        ) : null}
      </div>
    </section>
  );
}

function Items({ data, ar }: { data: InventoryViewModel; ar: boolean }) {
  return (
    <Cards
      empty={ar ? "لا توجد أصناف" : "No inventory items"}
      items={data.items.map((item) => ({
        id: item.id,
        title: ar ? item.nameAr : item.nameEn,
        details: [
          item.code,
          item.baseUnit,
          `${ar ? "حد إعادة الطلب" : "Reorder"}: ${item.reorderLevel}`,
          item.status,
        ],
      }))}
    />
  );
}

function Locations({ data, ar }: { data: InventoryViewModel; ar: boolean }) {
  return (
    <Cards
      empty={ar ? "لا توجد مواقع" : "No storage locations"}
      items={data.locations.map((item) => ({
        id: item.id,
        title: ar ? item.nameAr : item.nameEn,
        details: [item.code, item.locationType, item.status],
      }))}
    />
  );
}

function Lots({ data, ar }: { data: InventoryViewModel; ar: boolean }) {
  return (
    <Cards
      empty={ar ? "لا توجد دفعات" : "No inventory lots"}
      items={data.lots.map((lot) => ({
        id: lot.id,
        title: lot.lotNumber,
        details: [
          itemName(data, lot.itemId, ar),
          lot.expiryDate ?? (ar ? "بلا انتهاء" : "No expiry"),
          lot.status,
        ],
      }))}
    />
  );
}

function Cards({
  items,
  empty,
}: {
  readonly items: readonly {
    id: string;
    title: string;
    details: readonly string[];
  }[];
  readonly empty: string;
}) {
  if (items.length === 0) return <p role="status">{empty}</p>;
  return (
    <ul className="inventory-card-grid">
      {items.map((item) => (
        <li key={item.id}>
          <article>
            <h2>{item.title}</h2>
            {item.details.map((detail) => (
              <span key={detail}>{detail}</span>
            ))}
            <bdi>{item.id}</bdi>
          </article>
        </li>
      ))}
    </ul>
  );
}

function Balances({ data, ar }: { data: InventoryViewModel; ar: boolean }) {
  if (data.balances.length === 0)
    return <p role="status">{ar ? "لا توجد أرصدة" : "No stock balances"}</p>;
  return (
    <table>
      <caption>{ar ? "الأرصدة المشتقة" : "Derived balances"}</caption>
      <thead>
        <tr>
          <th>{ar ? "الصنف" : "Item"}</th>
          <th>{ar ? "الموقع" : "Location"}</th>
          <th>{ar ? "الدفعة" : "Lot"}</th>
          <th>{ar ? "الكمية" : "Quantity"}</th>
        </tr>
      </thead>
      <tbody>
        {data.balances.map((balance) => (
          <tr
            key={`${balance.locationId}:${balance.itemId}:${balance.lotId ?? "none"}`}
          >
            <td>{itemName(data, balance.itemId, ar)}</td>
            <td>{locationName(data, balance.locationId, ar)}</td>
            <td>
              <bdi>
                {balance.lotId === null ? "—" : lotName(data, balance.lotId)}
              </bdi>
            </td>
            <td>{balance.quantity}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

function Movements({
  data,
  ar,
  locale,
}: {
  data: InventoryViewModel;
  ar: boolean;
  locale: "ar" | "en";
}) {
  if (data.movements.length === 0)
    return <p role="status">{ar ? "لا توجد حركات" : "No stock movements"}</p>;
  return (
    <ul className="inventory-movement-list">
      {data.movements.map((movement) => (
        <li key={movement.id}>
          <strong>{movement.type}</strong>
          <span>
            {itemName(data, movement.itemId, ar)} ·{" "}
            {locationName(data, movement.locationId, ar)}
          </span>
          <span>{movement.quantityDelta}</span>
          <span>{movement.reason ?? movement.sourceType}</span>
          <time dateTime={movement.occurredAt}>
            {formatRiyadhInstant(movement.occurredAt, locale)}
          </time>
        </li>
      ))}
    </ul>
  );
}

function MovementActions({
  ar,
  data,
  disabled,
  onAdjust,
  onTransfer,
}: {
  ar: boolean;
  data: InventoryViewModel;
  disabled: boolean;
  onAdjust: (input: AdjustmentInput) => Promise<void>;
  onTransfer: (input: TransferInput) => Promise<void>;
}) {
  const [mode, setMode] = useState<"adjust" | "transfer">("adjust");
  const submit = async (event: SyntheticEvent<HTMLFormElement>) => {
    event.preventDefault();
    const form = event.currentTarget;
    const values = new FormData(form);
    try {
      if (mode === "adjust")
        await onAdjust({
          itemId: toText(values.get("itemId")),
          locationId: toText(values.get("locationId")),
          lotId: optional(values.get("lotId")),
          quantityDelta: toText(values.get("quantity")),
          reason: toText(values.get("reason")),
        });
      else
        await onTransfer({
          itemId: toText(values.get("itemId")),
          fromLocationId: toText(values.get("fromLocationId")),
          toLocationId: toText(values.get("toLocationId")),
          lotId: optional(values.get("lotId")),
          quantity: toText(values.get("quantity")),
          reason: toText(values.get("reason")),
        });
      form.reset();
    } catch {
      // Runtime error UI is authoritative; preserve the form for explicit reapplication.
    }
  };
  return (
    <section aria-labelledby="movement-action-title">
      <h2 id="movement-action-title">
        {ar ? "تسجيل حركة" : "Record movement"}
      </h2>
      <div>
        <button
          aria-pressed={mode === "adjust"}
          onClick={() => {
            setMode("adjust");
          }}
          type="button"
        >
          {ar ? "تسوية" : "Adjustment"}
        </button>
        <button
          aria-pressed={mode === "transfer"}
          onClick={() => {
            setMode("transfer");
          }}
          type="button"
        >
          {ar ? "تحويل" : "Transfer"}
        </button>
      </div>
      <form onSubmit={(event) => void submit(event)}>
        <Select
          name="itemId"
          label={ar ? "الصنف" : "Item"}
          options={data.items.map((item) => [
            item.id,
            ar ? item.nameAr : item.nameEn,
          ])}
        />
        {mode === "adjust" ? (
          <Select
            name="locationId"
            label={ar ? "الموقع" : "Location"}
            options={data.locations.map((item) => [
              item.id,
              ar ? item.nameAr : item.nameEn,
            ])}
          />
        ) : (
          <>
            <Select
              name="fromLocationId"
              label={ar ? "من موقع" : "From location"}
              options={data.locations.map((item) => [
                item.id,
                ar ? item.nameAr : item.nameEn,
              ])}
            />
            <Select
              name="toLocationId"
              label={ar ? "إلى موقع" : "To location"}
              options={data.locations.map((item) => [
                item.id,
                ar ? item.nameAr : item.nameEn,
              ])}
            />
          </>
        )}
        <Select
          optional
          name="lotId"
          label={ar ? "الدفعة" : "Lot"}
          options={data.lots.map((lot) => [lot.id, lot.lotNumber])}
        />
        <label>
          {ar ? "الكمية" : mode === "adjust" ? "Quantity delta" : "Quantity"}
          <input
            inputMode="decimal"
            min={mode === "transfer" ? "0.0001" : undefined}
            name="quantity"
            required
            step="0.0001"
            type="number"
          />
        </label>
        <label>
          {ar ? "السبب" : "Reason"}
          <textarea maxLength={1000} name="reason" required />
        </label>
        <button disabled={disabled} type="submit">
          {disabled
            ? ar
              ? "جارٍ الحفظ"
              : "Saving"
            : ar
              ? "تأكيد الحركة"
              : "Confirm movement"}
        </button>
      </form>
    </section>
  );
}

function Counts({
  ar,
  canManage,
  data,
  disabled,
  locale,
  onStart,
  onRecord,
  onComplete,
}: {
  ar: boolean;
  canManage: boolean;
  data: InventoryViewModel;
  disabled: boolean;
  locale: "ar" | "en";
  onStart: (locationId: string) => Promise<void>;
  onRecord: (
    countId: string,
    input: { itemId: string; lotId: string | null; countedQuantity: string },
  ) => Promise<void>;
  onComplete: (countId: string) => Promise<void>;
}) {
  const openCounts = data.counts.filter((count) => count.status === "OPEN");
  const submitStart = async (event: SyntheticEvent<HTMLFormElement>) => {
    event.preventDefault();
    const form = event.currentTarget;
    try {
      await onStart(toText(new FormData(form).get("locationId")));
      form.reset();
    } catch {
      // Preserve the selected location when the server rejects the operation.
    }
  };
  const submitLine = async (event: SyntheticEvent<HTMLFormElement>) => {
    event.preventDefault();
    const form = event.currentTarget;
    const values = new FormData(form);
    try {
      await onRecord(toText(values.get("countId")), {
        itemId: toText(values.get("itemId")),
        lotId: optional(values.get("lotId")),
        countedQuantity: toText(values.get("countedQuantity")),
      });
      form.reset();
    } catch {
      // Preserve counted values for explicit review and reapplication.
    }
  };
  return (
    <>
      {canManage ? (
        <section aria-labelledby="count-action-title">
          <h2 id="count-action-title">
            {ar ? "جرد المخزون" : "Stock count actions"}
          </h2>
          <form onSubmit={(event) => void submitStart(event)}>
            <Select
              name="locationId"
              label={ar ? "موقع الجرد" : "Count location"}
              options={data.locations.map((location) => [
                location.id,
                ar ? location.nameAr : location.nameEn,
              ])}
            />
            <button disabled={disabled} type="submit">
              {ar ? "بدء الجرد" : "Start count"}
            </button>
          </form>
          {openCounts.length > 0 ? (
            <form onSubmit={(event) => void submitLine(event)}>
              <Select
                name="countId"
                label={ar ? "الجرد المفتوح" : "Open count"}
                options={openCounts.map((count) => [
                  count.id,
                  locationName(data, count.locationId, ar),
                ])}
              />
              <Select
                name="itemId"
                label={ar ? "الصنف" : "Item"}
                options={data.items.map((item) => [
                  item.id,
                  ar ? item.nameAr : item.nameEn,
                ])}
              />
              <Select
                optional
                name="lotId"
                label={ar ? "الدفعة" : "Lot"}
                options={data.lots.map((lot) => [lot.id, lot.lotNumber])}
              />
              <label>
                {ar ? "الكمية المعدودة" : "Counted quantity"}
                <input
                  inputMode="decimal"
                  min="0"
                  name="countedQuantity"
                  required
                  type="number"
                  step="0.0001"
                />
              </label>
              <button disabled={disabled} type="submit">
                {ar ? "حفظ سطر الجرد" : "Record count line"}
              </button>
            </form>
          ) : null}
        </section>
      ) : null}
      {data.counts.length === 0 ? (
        <p role="status">{ar ? "لا توجد عمليات جرد" : "No stock counts"}</p>
      ) : (
        <ul>
          {data.counts.map((count) => (
            <CountCard
              ar={ar}
              canManage={canManage}
              count={count}
              data={data}
              disabled={disabled}
              key={count.id}
              locale={locale}
              onComplete={onComplete}
            />
          ))}
        </ul>
      )}
    </>
  );
}

function CountCard({
  ar,
  canManage,
  count,
  data,
  disabled,
  locale,
  onComplete,
}: {
  ar: boolean;
  canManage: boolean;
  count: StockCountView;
  data: InventoryViewModel;
  disabled: boolean;
  locale: "ar" | "en";
  onComplete: (id: string) => Promise<void>;
}) {
  return (
    <li>
      <article>
        <h2>{locationName(data, count.locationId, ar)}</h2>
        <span>{count.status}</span>
        <time dateTime={count.startedAt}>
          {formatRiyadhInstant(count.startedAt, locale)}
        </time>
        <span>
          {ar ? "إجمالي الفروقات" : "Total variance"}: {count.varianceTotal}
        </span>
        {count.lines.map((line) => (
          <p key={line.id}>
            {itemName(data, line.itemId, ar)}: {line.expectedQuantity} →{" "}
            {line.countedQuantity} ({line.varianceQuantity})
          </p>
        ))}
        {canManage && count.status === "OPEN" ? (
          <button
            disabled={disabled || count.lines.length === 0}
            onClick={() => void onComplete(count.id).catch(() => undefined)}
            type="button"
          >
            {ar ? "إكمال وترحيل الفروقات" : "Complete and post variances"}
          </button>
        ) : null}
      </article>
    </li>
  );
}

function Select({
  label,
  name,
  options,
  optional = false,
}: {
  label: string;
  name: string;
  options: readonly (readonly [string, string])[];
  optional?: boolean;
}) {
  return (
    <label>
      {label}
      <select name={name} required={!optional}>
        <option value="">{optional ? "—" : "Select"}</option>
        {options.map(([id, text]) => (
          <option key={id} value={id}>
            {text}
          </option>
        ))}
      </select>
    </label>
  );
}

const optional = (value: FormDataEntryValue | null) =>
  value === null || toText(value) === "" ? null : toText(value);
const itemName = (data: InventoryViewModel, id: string, ar: boolean) => {
  const item = data.items.find((candidate) => candidate.id === id);
  return item === undefined ? id : ar ? item.nameAr : item.nameEn;
};
const locationName = (data: InventoryViewModel, id: string, ar: boolean) => {
  const location = data.locations.find((candidate) => candidate.id === id);
  return location === undefined ? id : ar ? location.nameAr : location.nameEn;
};
const lotName = (data: InventoryViewModel, id: string) =>
  data.lots.find((candidate) => candidate.id === id)?.lotNumber ?? id;
const sectionLabel = (section: InventorySection, ar: boolean) =>
  ({
    items: ar ? "الأصناف" : "Items",
    locations: ar ? "المواقع" : "Locations",
    lots: ar ? "الدفعات" : "Lots",
    balances: ar ? "الأرصدة" : "Balances",
    movements: ar ? "الحركات" : "Movements",
    counts: ar ? "الجرد" : "Counts",
  })[section];

export default InventoryPage;
