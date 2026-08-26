import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { formatDateOnly, parseDateOnly } from "@shared/api/adapters/date-time";
import { formatMoney, parseMoney } from "@shared/api/adapters/money";
import {
  priceEditorQueryKey,
  type PriceEditorRowViewModel,
  type PriceEditorState,
} from "./model";
import {
  requirePriceChangeConfirmation,
  type PriceChangeSummary,
} from "./mutation-safety";

function formString(data: FormData, key: string): string {
  const value = data.get(key);
  return typeof value === "string" ? value : "";
}

export function PriceEditorPage({
  locale,
  scope,
  state = { kind: "disabled" },
  onCreatePrice,
  onUpdatePrice,
  onDeactivatePrice,
  confirmPriceChange,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: PriceEditorState;
  readonly onCreatePrice?: (values: Readonly<Record<string, string>>) => void;
  readonly onUpdatePrice?: (
    price: PriceEditorRowViewModel,
    values: Readonly<Record<string, string>>,
  ) => void;
  readonly onDeactivatePrice?: (price: PriceEditorRowViewModel) => void;
  readonly confirmPriceChange?: (
    summary: PriceChangeSummary,
  ) => boolean | Promise<boolean>;
}) {
  const ar = locale === "ar";
  const itemId = window.location.pathname.split("/")[3] ?? "";
  return (
    <section
      aria-labelledby="price-editor-title"
      className="price-editor-page"
      data-query-scope={priceEditorQueryKey(scope, itemId).slice(2).join(":")}
    >
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "القوائم", "العناصر", "الأسعار"]
            : ["Home", "Menus", "Items", "Prices"]
        }
        title={ar ? "محرر الأسعار" : "Price Editor"}
      />
      <h1 id="price-editor-title">{ar ? "محرر الأسعار" : "Price Editor"}</h1>
      {state.kind === "success" ? (
        <>
          <header>
            <p>
              {ar
                ? "القيم المالية معتمدة من الخادم."
                : "Money values are server-authoritative."}
            </p>
            {state.effectivePrice ? (
              <p>
                {ar ? "السعر الفعّال اليوم: " : "Effective price today: "}
                {formatMoney(
                  parseMoney({
                    amount: state.effectivePrice.amount,
                    currency: state.effectivePrice.currency,
                  }),
                  locale,
                )}
              </p>
            ) : null}
          </header>
          {state.canManage ? (
            <form
              className="price-editor-form"
              onSubmit={(event) => {
                event.preventDefault();
                if (
                  onCreatePrice === undefined ||
                  confirmPriceChange === undefined
                )
                  return;
                const data = new FormData(event.currentTarget);
                const values = Object.freeze({
                  outletId: formString(data, "outletId"),
                  salesChannelId: formString(data, "salesChannelId"),
                  price: formString(data, "price"),
                  currency: state.currency,
                  taxIncluded:
                    data.get("taxIncluded") === "on" ? "true" : "false",
                  validFrom: formString(data, "validFrom"),
                  validTo: formString(data, "validTo"),
                });
                const selectedOutlet = (() => {
                  const option = state.outlets.find(
                    (outlet) => outlet.id === values.outletId,
                  );
                  return option
                    ? ar
                      ? (option.labelAr ?? option.label)
                      : option.label
                    : ar
                      ? "كل الفروع"
                      : "All outlets";
                })();
                const selectedChannel = (() => {
                  const option = state.salesChannels.find(
                    (channel) => channel.id === values.salesChannelId,
                  );
                  return option
                    ? ar
                      ? (option.labelAr ?? option.label)
                      : option.label
                    : ar
                      ? "كل قنوات البيع"
                      : "All sales channels";
                })();
                const confirmation = requirePriceChangeConfirmation(
                  {
                    itemLabel: ar ? "عنصر القائمة الحالي" : "Current item",
                    outletLabel: selectedOutlet,
                    salesChannelLabel: selectedChannel,
                    exactAmount: values.price,
                    currency: values.currency,
                    taxIncluded: values.taxIncluded === "true",
                    validFrom: values.validFrom,
                    validTo:
                      values.validTo.length === 0 ? null : values.validTo,
                  },
                  confirmPriceChange,
                );
                if (typeof confirmation === "boolean") {
                  if (confirmation) onCreatePrice(values);
                } else {
                  void confirmation.then((confirmed) => {
                    if (confirmed) onCreatePrice(values);
                  });
                }
              }}
            >
              <h2>{ar ? "إضافة سعر" : "Add price"}</h2>
              <label>
                {ar ? "الفرع" : "Outlet"}
                <select name="outletId">
                  <option value="">{ar ? "كل الفروع" : "All outlets"}</option>
                  {state.outlets.map((outlet) => (
                    <option key={outlet.id} value={outlet.id}>
                      {ar ? (outlet.labelAr ?? outlet.label) : outlet.label}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                {ar ? "قناة البيع" : "Sales channel"}
                <select name="salesChannelId">
                  <option value="">
                    {ar ? "كل قنوات البيع" : "All sales channels"}
                  </option>
                  {state.salesChannels.map((channel) => (
                    <option key={channel.id} value={channel.id}>
                      {ar ? (channel.labelAr ?? channel.label) : channel.label}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                {ar ? "المبلغ الدقيق" : "Exact amount"}
                <input
                  autoComplete="off"
                  inputMode="decimal"
                  name="price"
                  pattern="(?:0|[1-9][0-9]*)(?:\.[0-9]{1,4})?"
                  required
                  type="text"
                />
              </label>
              <label>
                {ar ? "العملة" : "Currency"}
                <input dir="ltr" readOnly value={state.currency} />
              </label>
              <label>
                <input name="taxIncluded" type="hidden" value="false" />
                <span>
                  {ar
                    ? "السعر غير شامل ضريبة القيمة المضافة؛ يحتسب الخادم الضريبة عند إتمام الطلب."
                    : "Price excludes VAT; the backend calculates VAT during checkout."}
                </span>
              </label>
              <label>
                {ar ? "صالح من" : "Valid from"}
                <input name="validFrom" required type="date" />
              </label>
              <label>
                {ar ? "صالح حتى" : "Valid to"}
                <input name="validTo" type="date" />
              </label>
              <p role="note">
                {ar
                  ? "الحالة والتعارضات يعتمدها الخادم."
                  : "Status and overlap conflicts are server-authoritative."}
              </p>
              <section
                aria-label={ar ? "ملخص تغيير مدقق" : "Audited change summary"}
              >
                <h3>{ar ? "راجع التغيير قبل الحفظ" : "Review before save"}</h3>
                <p>
                  {ar
                    ? "ستظهر تفاصيل المبلغ والنطاق والضريبة والتواريخ للتأكيد."
                    : "Amount, scope, tax, and validity details require confirmation."}
                </p>
              </section>
              <button
                disabled={
                  onCreatePrice === undefined ||
                  confirmPriceChange === undefined
                }
                type="submit"
              >
                {ar ? "إنشاء السعر" : "Create price"}
              </button>
            </form>
          ) : null}
          {state.prices.length === 0 ? (
            <p role="status">{ar ? "لا توجد أسعار" : "No prices exist"}</p>
          ) : (
            <section aria-labelledby="price-history-title">
              <h2 id="price-history-title">
                {ar ? "سجل الأسعار" : "Price history"}
              </h2>
              <ul className="price-card-grid">
                {state.prices.map((price) => (
                  <li key={price.id}>
                    <PriceCard
                      businessDate={state.businessDate}
                      canManage={state.canManage}
                      locale={locale}
                      outlets={state.outlets}
                      price={price}
                      salesChannels={state.salesChannels}
                      {...(onUpdatePrice === undefined
                        ? {}
                        : { onUpdate: onUpdatePrice })}
                      {...(onDeactivatePrice === undefined
                        ? {}
                        : { onDeactivate: onDeactivatePrice })}
                    />
                  </li>
                ))}
              </ul>
            </section>
          )}
        </>
      ) : (
        <section
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          role={state.kind === "validation" ? "alert" : "status"}
        >
          <h2>{priceStateMessage(state.kind, ar)}</h2>
          {state.kind === "validation" ? (
            <p>
              {ar
                ? "راجع المبلغ والعملة ونطاق التاريخ."
                : "Review the amount, currency, and date range."}
            </p>
          ) : null}
        </section>
      )}
    </section>
  );
}

function PriceCard({
  canManage,
  businessDate,
  locale,
  outlets,
  price,
  salesChannels,
  onUpdate,
  onDeactivate,
}: {
  readonly canManage: boolean;
  readonly businessDate: string;
  readonly locale: "ar" | "en";
  readonly outlets: readonly { id: string; label: string; labelAr?: string }[];
  readonly price: PriceEditorRowViewModel;
  readonly salesChannels: readonly {
    id: string;
    label: string;
    labelAr?: string;
  }[];
  readonly onUpdate?: (
    price: PriceEditorRowViewModel,
    values: Readonly<Record<string, string>>,
  ) => void;
  readonly onDeactivate?: (price: PriceEditorRowViewModel) => void;
}) {
  const ar = locale === "ar";
  const outlet = outlets.find((option) => option.id === price.outletId);
  const channel = salesChannels.find(
    (option) => option.id === price.salesChannelId,
  );
  const scheduledState =
    price.status !== "ACTIVE"
      ? "INACTIVE"
      : price.validFrom > businessDate
        ? "SCHEDULED"
        : price.validTo !== null && price.validTo < businessDate
          ? "EXPIRED"
          : "CURRENT";
  return (
    <article className="price-card">
      <h2 dir="ltr">
        {formatMoney(
          parseMoney({ amount: price.amount, currency: price.currency }),
          locale,
        )}
      </h2>
      <dl>
        <div>
          <dt>{ar ? "الحالة" : "Status"}</dt>
          <dd dir="ltr">{scheduledState}</dd>
        </div>
        <div>
          <dt>{ar ? "الفرع" : "Outlet"}</dt>
          <dd>
            {outlet
              ? ar
                ? (outlet.labelAr ?? outlet.label)
                : outlet.label
              : ar
                ? "كل الفروع"
                : "All outlets"}
          </dd>
        </div>
        <div>
          <dt>{ar ? "قناة البيع" : "Sales channel"}</dt>
          <dd>
            {channel
              ? ar
                ? (channel.labelAr ?? channel.label)
                : channel.label
              : ar
                ? "كل القنوات"
                : "All channels"}
          </dd>
        </div>
        <div>
          <dt>{ar ? "شامل الضريبة" : "Tax included"}</dt>
          <dd>{price.taxIncluded ? (ar ? "نعم" : "Yes") : ar ? "لا" : "No"}</dd>
        </div>
        <div>
          <dt>{ar ? "صالح من" : "Valid from"}</dt>
          <dd>{formatDateOnly(parseDateOnly(price.validFrom), locale)}</dd>
        </div>
        <div>
          <dt>{ar ? "صالح حتى" : "Valid to"}</dt>
          <dd>
            {price.validTo === null
              ? ar
                ? "بدون تاريخ انتهاء"
                : "No end date"
              : formatDateOnly(parseDateOnly(price.validTo), locale)}
          </dd>
        </div>
      </dl>
      {canManage ? (
        <div className="price-actions">
          <details>
            <summary>{ar ? "تعديل" : "Edit"}</summary>
            <form
              onSubmit={(event) => {
                event.preventDefault();
                if (onUpdate === undefined) return;
                const data = new FormData(event.currentTarget);
                onUpdate(
                  price,
                  Object.freeze({
                    price: formString(data, "price"),
                    currency: price.currency,
                    taxIncluded:
                      data.get("taxIncluded") === "on" ? "true" : "false",
                    validFrom: formString(data, "validFrom"),
                    validTo: formString(data, "validTo"),
                  }),
                );
              }}
            >
              <label>
                {ar ? "المبلغ الدقيق" : "Exact amount"}
                <input
                  defaultValue={price.amount}
                  inputMode="decimal"
                  name="price"
                  pattern="(?:0|[1-9][0-9]*)(?:\.[0-9]{1,4})?"
                  required
                />
              </label>
              <label>
                  <input name="taxIncluded" type="hidden" value="false" />
                  <span>
                    {ar
                      ? "سيتم حفظ السعر دون الضريبة، ويحتسب الخادم الضريبة عند إتمام الطلب."
                      : "The price will be saved excluding VAT; the backend calculates VAT during checkout."}
                  </span>
              </label>
              <label>
                {ar ? "صالح من" : "Valid from"}
                <input
                  defaultValue={price.validFrom}
                  name="validFrom"
                  required
                  type="date"
                />
              </label>
              <label>
                {ar ? "صالح حتى" : "Valid to"}
                <input
                  defaultValue={price.validTo ?? ""}
                  name="validTo"
                  type="date"
                />
              </label>
              <button disabled={onUpdate === undefined} type="submit">
                {ar ? "حفظ السعر" : "Save price"}
              </button>
            </form>
          </details>
          <button
            disabled={onDeactivate === undefined || price.status !== "ACTIVE"}
            onClick={() => onDeactivate?.(price)}
            type="button"
          >
            {ar ? "إلغاء التفعيل" : "Deactivate"}
          </button>
        </div>
      ) : null}
    </article>
  );
}

function priceStateMessage(
  kind: Exclude<PriceEditorState["kind"], "success">,
  ar: boolean,
): string {
  const messages = {
    loading: ["جارٍ تحميل الأسعار", "Loading prices"],
    empty: ["لا توجد أسعار", "No prices exist"],
    "filtered-empty": ["لا توجد أسعار مطابقة", "No matching prices"],
    "permission-limited": [
      "الوصول إلى الأسعار محدود",
      "Price access is limited",
    ],
    validation: ["تعذر حفظ السعر", "The price could not be saved"],
    conflict: ["تم تحديث السعر على الخادم", "The price changed on the server"],
    "rate-limited": [
      "طلبات كثيرة، حاول لاحقًا",
      "Too many requests; try again later",
    ],
    "integration-error": ["تعذر تحميل الأسعار", "Prices could not be loaded"],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["محرر الأسعار غير متاح", "Price Editor is unavailable"],
    submitting: ["جارٍ حفظ السعر", "Saving price"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

export default PriceEditorPage;
