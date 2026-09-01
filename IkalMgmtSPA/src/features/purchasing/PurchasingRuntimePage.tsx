import { useMemo, useState, type SyntheticEvent } from "react";
import { Link, useNavigate } from "react-router-dom";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import type { CurrentScope } from "@shared/scope/current-scope";
import { requestConfirmation } from "@shared/ui/confirmation-flow";
import { PageMeta } from "@shared/ui/PageMeta";
import { formatCurrencyAmount } from "@shared/api/adapters/money";
import {
  approveOrder,
  cancelOrder,
  createOrder,
  createSupplier,
  loadPurchasing,
  receiveGoods,
  submitOrder,
  updateOrder,
  type PurchaseOrderInput,
  type ReceiptInput,
  type SupplierInput,
} from "./api";
import {
  allowedOrderActions,
  outstandingQuantity,
  purchasingQueryKey,
  type PurchaseOrderView,
  type PurchasingWorkspace,
  type GoodsReceiptView,
} from "./model";

export function PurchasingRuntimePage({
  locale,
  scope,
  session,
  view,
  resourceId,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
  readonly view:
    | "queue"
    | "suppliers"
    | "order-editor"
    | "order-detail"
    | "receipt-editor"
    | "receipts"
    | "receipt-detail";
  readonly resourceId: string | null;
}) {
  const [revision, setRevision] = useState(0);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const navigate = useNavigate();
  const allowed = sessionHasPermission(session, Permission.PurchasingManage);
  const result = useBackendResource(
    JSON.stringify([purchasingQueryKey(scope, locale), revision, allowed]),
    (signal) =>
      allowed
        ? loadPurchasing(locale, signal)
        : Promise.reject(new Error("permission-limited")),
  );
  if (!allowed)
    return (
      <p role="alert">
        {locale === "ar"
          ? "صلاحية المشتريات مطلوبة."
          : "Purchasing permission is required."}
      </p>
    );
  if (result.kind !== "success")
    return (
      <p
        aria-busy={result.kind === "loading"}
        role={result.kind === "loading" ? "status" : "alert"}
      >
        {result.kind === "loading"
          ? locale === "ar"
            ? "جارٍ تحميل المشتريات"
            : "Loading purchasing"
          : locale === "ar"
            ? "تعذر تحميل المشتريات"
            : "Purchasing could not be loaded"}
      </p>
    );
  const run = async (
    title: string,
    consequence: string,
    action: () => Promise<unknown>,
    destination?: string,
  ) => {
    const confirmed = await requestConfirmation({
      title,
      consequence,
      scope:
        scope.legalEntity?.label ?? scope.company?.label ?? "Purchasing scope",
    });
    if (!confirmed) return;
    setBusy(true);
    setError(null);
    try {
      await action();
      setRevision((v) => v + 1);
      if (destination) await navigate(destination);
    } catch {
      setError(
        locale === "ar"
          ? "رفض الخادم العملية. حدّث البيانات وراجع الحالة والكميات."
          : "The server rejected the operation. Refresh and review the state and quantities.",
      );
      throw new Error("purchasing mutation rejected");
    } finally {
      setBusy(false);
    }
  };
  const order =
    resourceId === null
      ? undefined
      : result.value.orders.find((v) => v.id === resourceId);
  const receipt =
    resourceId === null
      ? undefined
      : result.value.receipts.find((v) => v.id === resourceId);
  return (
    <section aria-labelledby="purchasing-title">
      <PageMeta
        breadcrumbs={
          locale === "ar" ? ["الرئيسية", "المشتريات"] : ["Home", "Purchasing"]
        }
        title={locale === "ar" ? "المشتريات" : "Purchasing"}
      />
      <h1 id="purchasing-title">
        {locale === "ar" ? "المشتريات" : "Purchasing"}
      </h1>
      <p>
        {locale === "ar"
          ? "الإجماليات وحالات الاستلام يملكها الخادم؛ ترحّل الإيصالات المخزون مباشرة."
          : "Totals and receipt states are server-owned; posted receipts flow directly to inventory."}
      </p>
      <Nav ar={locale === "ar"} />
      {error ? <p role="alert">{error}</p> : null}
      {view === "queue" ? (
        <Queue ar={locale === "ar"} data={result.value} />
      ) : null}
      {view === "suppliers" ? (
        <Suppliers
          ar={locale === "ar"}
          data={result.value}
          disabled={busy}
          legalEntityId={scope.legalEntity?.id ?? null}
          onCreate={(input) =>
            run(
              "Create supplier",
              "Create a supplier in the displayed legal-entity scope.",
              () => createSupplier(locale, input),
            )
          }
        />
      ) : null}
      {view === "order-editor" ? (
        <OrderEditor
          ar={locale === "ar"}
          data={result.value}
          disabled={busy}
          {...(order === undefined ? {} : { order })}
          legalEntityId={scope.legalEntity?.id ?? order?.legalEntityId ?? null}
          onSave={(input) =>
            run(
              order ? "Update purchase order" : "Create purchase order",
              "Save exact quantities and prices. The server recalculates every total.",
              () =>
                order
                  ? updateOrder(locale, order.id, input)
                  : createOrder(locale, input),
              "/purchasing/purchase-orders",
            )
          }
        />
      ) : null}
      {view === "order-detail" ? (
        order ? (
          <OrderDetail
            ar={locale === "ar"}
            data={result.value}
            disabled={busy}
            order={order}
            onAction={(action, reason) =>
              run(
                action,
                action === "receive"
                  ? "Open a goods receipt that will post immutable stock movements."
                  : `Move ${order.orderNumber} through the server-owned state machine.`,
                () =>
                  action === "submit"
                    ? submitOrder(locale, order.id)
                    : action === "approve"
                      ? approveOrder(locale, order.id)
                      : action === "cancel"
                        ? cancelOrder(locale, order.id, reason ?? "")
                        : Promise.resolve(),
                action === "receive"
                  ? `/purchasing/purchase-orders/${order.id}/receipts/new`
                  : undefined,
              )
            }
          />
        ) : (
          <p role="alert">
            {locale === "ar"
              ? "أمر الشراء غير موجود"
              : "Purchase order is unavailable"}
          </p>
        )
      ) : null}
      {view === "receipt-editor" ? (
        order ? (
          <ReceiptEditor
            ar={locale === "ar"}
            data={result.value}
            disabled={busy}
            order={order}
            onSave={(input) =>
              run(
                "Post goods receipt",
                "Post immutable receipt movements to the selected inventory destination.",
                () => receiveGoods(locale, order.id, input),
                "/purchasing/goods-receipts",
              )
            }
          />
        ) : (
          <p role="alert">
            {locale === "ar"
              ? "أمر الشراء غير موجود"
              : "Purchase order is unavailable"}
          </p>
        )
      ) : null}
      {view === "receipts" ? (
        <Receipts ar={locale === "ar"} data={result.value} />
      ) : null}
      {view === "receipt-detail" ? (
        receipt ? (
          <ReceiptDetail
            ar={locale === "ar"}
            data={result.value}
            receipt={receipt}
          />
        ) : (
          <p role="alert">
            {locale === "ar"
              ? "الإيصال غير موجود"
              : "Goods receipt is unavailable"}
          </p>
        )
      ) : null}
    </section>
  );
}

function Nav({ ar }: { ar: boolean }) {
  return (
    <nav aria-label={ar ? "المشتريات" : "Purchasing"}>
      <Link to="/purchasing/purchase-orders">
        {ar ? "أوامر الشراء" : "Purchase orders"}
      </Link>
      {" · "}
      <Link to="/purchasing/suppliers">{ar ? "الموردون" : "Suppliers"}</Link>
      {" · "}
      <Link to="/purchasing/goods-receipts">
        {ar ? "إيصالات البضاعة" : "Goods receipts"}
      </Link>
    </nav>
  );
}
function Queue({ ar, data }: { ar: boolean; data: PurchasingWorkspace }) {
  const [status, setStatus] = useState("ALL");
  const [supplier, setSupplier] = useState("ALL");
  const values = useMemo(
    () =>
      data.orders.filter(
        (o) =>
          (status === "ALL" || o.status === status) &&
          (supplier === "ALL" || o.supplierId === supplier),
      ),
    [data.orders, status, supplier],
  );
  return (
    <>
      <header>
        <h2>{ar ? "قائمة أوامر الشراء" : "Purchase-order queue"}</h2>
        <Link to="/purchasing/purchase-orders/new">
          {ar ? "إنشاء أمر" : "Create PO"}
        </Link>
      </header>
      <label className="md-select-control">
        <span className="visually-hidden">{ar ? "الحالة" : "Status"}</span>
        <select
          aria-label={ar ? "الحالة" : "Status"}
          value={status}
          onChange={(e) => {
            setStatus(e.target.value);
          }}
        >
          <option value="ALL">{ar ? "الحالة: الكل" : "Status: All"}</option>
          {[
            "DRAFT",
            "SUBMITTED",
            "APPROVED",
            "PARTIALLY_RECEIVED",
            "RECEIVED",
            "CANCELED",
          ].map((v) => (
            <option key={v}>{v}</option>
          ))}
        </select>
      </label>
      <label className="md-select-control">
        <span className="visually-hidden">{ar ? "المورد" : "Supplier"}</span>
        <select
          aria-label={ar ? "المورد" : "Supplier"}
          value={supplier}
          onChange={(e) => {
            setSupplier(e.target.value);
          }}
        >
          <option value="ALL">{ar ? "المورد: الكل" : "Supplier: All"}</option>
          {data.suppliers.map((s) => (
            <option key={s.id} value={s.id}>
              {ar ? s.nameAr : s.nameEn}
            </option>
          ))}
        </select>
      </label>
      <table>
        <caption>
          {ar
            ? `${String(values.length)} أمر`
            : `${String(values.length)} purchase orders`}
        </caption>
        <thead>
          <tr>
            <th>{ar ? "الرقم" : "Number"}</th>
            <th>{ar ? "المورد" : "Supplier"}</th>
            <th>{ar ? "الحالة" : "Status"}</th>
            <th>{ar ? "الإجمالي" : "Total"}</th>
          </tr>
        </thead>
        <tbody>
          {values.map((o) => (
            <tr key={o.id}>
              <td>
                <Link to={`/purchasing/purchase-orders/${o.id}`}>
                  {o.orderNumber}
                </Link>
              </td>
              <td>{supplierName(data, o.supplierId, ar)}</td>
              <td>{o.status}</td>
              <td>
                <bdi>{money(o.grandTotal, o.currency, ar)}</bdi>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </>
  );
}
function Suppliers({
  ar,
  data,
  disabled,
  legalEntityId,
  onCreate,
}: {
  ar: boolean;
  data: PurchasingWorkspace;
  disabled: boolean;
  legalEntityId: string | null;
  onCreate: (v: SupplierInput) => Promise<void>;
}) {
  const submit = async (e: SyntheticEvent<HTMLFormElement>) => {
    e.preventDefault();
    if (!legalEntityId) return;
    const f = e.currentTarget,
      v = new FormData(f);
    const contactEmail = field(v, "contactEmail");
    await onCreate({
      legalEntityId,
      code: field(v, "code"),
      nameEn: field(v, "nameEn"),
      nameAr: field(v, "nameAr"),
      ...(contactEmail === "" ? {} : { contactEmail }),
      status: "ACTIVE",
    });
    f.reset();
  };
  return (
    <>
      <h2>{ar ? "الموردون" : "Suppliers"}</h2>
      {legalEntityId ? (
        <form onSubmit={(e) => void submit(e).catch(() => undefined)}>
          <input name="code" required placeholder={ar ? "الرمز" : "Code"} />
          <input name="nameEn" required placeholder="English name" />
          <input name="nameAr" required placeholder="الاسم العربي" />
          <input
            name="contactEmail"
            type="email"
            placeholder={ar ? "البريد" : "Email"}
          />
          <button disabled={disabled}>
            {ar ? "إضافة مورد" : "Add supplier"}
          </button>
        </form>
      ) : (
        <p role="note">
          {ar
            ? "اختر نطاق كيان قانوني لإنشاء مورد."
            : "Select a legal-entity scope to create a supplier."}
        </p>
      )}
      <ul>
        {data.suppliers.map((s) => (
          <li key={s.id}>
            <strong>{ar ? s.nameAr : s.nameEn}</strong> — {s.code} — {s.status}
          </li>
        ))}
      </ul>
    </>
  );
}
function OrderEditor({
  ar,
  data,
  disabled,
  order,
  legalEntityId,
  onSave,
}: {
  ar: boolean;
  data: PurchasingWorkspace;
  disabled: boolean;
  order?: PurchaseOrderView;
  legalEntityId: string | null;
  onSave: (v: PurchaseOrderInput) => Promise<void>;
}) {
  const submit = async (e: SyntheticEvent<HTMLFormElement>) => {
    e.preventDefault();
    if (!legalEntityId) return;
    const f = e.currentTarget,
      v = new FormData(f);
    const expectedDate = field(v, "expectedDate");
    const notes = field(v, "notes");
    await onSave({
      legalEntityId,
      supplierId: field(v, "supplierId"),
      orderNumber: field(v, "orderNumber"),
      currency: field(v, "currency").toUpperCase(),
      orderDate: field(v, "orderDate"),
      ...(expectedDate === "" ? {} : { expectedDate }),
      ...(notes === "" ? {} : { notes }),
      lines: [
        {
          inventoryItemId: field(v, "inventoryItemId"),
          quantity: field(v, "quantity"),
          unitPrice: field(v, "unitPrice"),
          taxRate: field(v, "taxRate"),
        },
      ],
    });
  };
  return (
    <>
      <h2>
        {order
          ? ar
            ? "تعديل أمر شراء"
            : "Edit purchase order"
          : ar
            ? "أمر شراء جديد"
            : "New purchase order"}
      </h2>
      {legalEntityId ? (
        <form onSubmit={(e) => void submit(e).catch(() => undefined)}>
          <Select
            name="supplierId"
            label={ar ? "المورد" : "Supplier"}
            initial={order?.supplierId}
            options={data.suppliers
              .filter(
                (s) =>
                  s.status === "ACTIVE" && s.legalEntityId === legalEntityId,
              )
              .map((s) => [s.id, ar ? s.nameAr : s.nameEn])}
          />
          <Input
            name="orderNumber"
            label={ar ? "رقم الأمر" : "Order number"}
            initial={order?.orderNumber}
          />
          <Input
            name="currency"
            label={ar ? "العملة" : "Currency"}
            initial={order?.currency ?? "SAR"}
          />
          <Input
            type="date"
            name="orderDate"
            label={ar ? "تاريخ الأمر" : "Order date"}
            initial={order?.orderDate}
          />
          <Input
            type="date"
            optional
            name="expectedDate"
            label={ar ? "التاريخ المتوقع" : "Expected date"}
            initial={order?.expectedDate ?? undefined}
          />
          <Select
            name="inventoryItemId"
            label={ar ? "صنف المخزون" : "Inventory item"}
            initial={order?.lines[0]?.inventoryItemId}
            options={data.items.map((i) => [i.id, ar ? i.nameAr : i.nameEn])}
          />
          <Input
            decimal
            name="quantity"
            label={ar ? "الكمية" : "Quantity"}
            initial={order?.lines[0]?.quantity}
          />
          <Input
            decimal
            name="unitPrice"
            label={ar ? "سعر الوحدة" : "Unit price"}
            initial={order?.lines[0]?.unitPrice}
          />
          <Input
            decimal
            name="taxRate"
            label={ar ? "نسبة الضريبة" : "Tax rate"}
            initial={order?.lines[0]?.taxRate ?? "15.0000"}
          />
          <label>
            {ar ? "ملاحظات" : "Notes"}
            <textarea name="notes" defaultValue={order?.notes ?? ""} />
          </label>
          <p>
            {ar
              ? "الإجماليات المعروضة بعد الحفظ محسوبة من الخادم."
              : "Displayed totals are calculated by the server after save."}
          </p>
          <button disabled={disabled}>
            {ar ? "حفظ المسودة" : "Save draft"}
          </button>
        </form>
      ) : (
        <p role="alert">
          {ar ? "اختر كيانًا قانونيًا." : "Select a legal entity."}
        </p>
      )}
    </>
  );
}
function OrderDetail({
  ar,
  data,
  order,
  disabled,
  onAction,
}: {
  ar: boolean;
  data: PurchasingWorkspace;
  order: PurchaseOrderView;
  disabled: boolean;
  onAction: (a: string, r?: string) => Promise<void>;
}) {
  const actions = allowedOrderActions(order);
  const [canceling, setCanceling] = useState(false);
  const [reason, setReason] = useState("");
  return (
    <article>
      <h2>{order.orderNumber}</h2>
      <p>
        {supplierName(data, order.supplierId, ar)} · {order.status}
      </p>
      <p>
        <strong>
          {ar ? "الإجمالي" : "Total"}:{" "}
          <bdi>{money(order.grandTotal, order.currency, ar)}</bdi>
        </strong>{" "}
        ({money(order.subtotal, order.currency, ar)} +{" "}
        {money(order.taxTotal, order.currency, ar)})
      </p>
      <table>
        <thead>
          <tr>
            <th>{ar ? "الصنف" : "Item"}</th>
            <th>{ar ? "مطلوب" : "Ordered"}</th>
            <th>{ar ? "مستلم" : "Received"}</th>
            <th>{ar ? "متبقٍ" : "Outstanding"}</th>
            <th>{ar ? "الإجمالي" : "Total"}</th>
          </tr>
        </thead>
        <tbody>
          {order.lines.map((l) => (
            <tr key={l.id}>
              <td>{itemName(data, l.inventoryItemId, ar)}</td>
              <td>{l.quantity}</td>
              <td>{l.receivedQuantity}</td>
              <td>{outstandingQuantity(l)}</td>
              <td>{money(l.total, order.currency, ar)}</td>
            </tr>
          ))}
        </tbody>
      </table>
      {actions.edit ? (
        <Link to={`/purchasing/purchase-orders/${order.id}/edit`}>
          {ar ? "تعديل" : "Edit"}
        </Link>
      ) : null}{" "}
      {actions.submit ? (
        <button
          disabled={disabled}
          onClick={() => void onAction("submit").catch(() => undefined)}
        >
          {ar ? "إرسال" : "Submit"}
        </button>
      ) : null}{" "}
      {actions.approve ? (
        <button
          disabled={disabled}
          onClick={() => void onAction("approve").catch(() => undefined)}
        >
          {ar ? "اعتماد" : "Approve"}
        </button>
      ) : null}{" "}
      {actions.receive ? (
        <button
          disabled={disabled}
          onClick={() => void onAction("receive").catch(() => undefined)}
        >
          {ar ? "استلام بضاعة" : "Receive goods"}
        </button>
      ) : null}{" "}
      {actions.cancel ? (
        canceling ? (
          <span>
            <label>
              {ar ? "سبب الإلغاء" : "Cancellation reason"}
              <input
                maxLength={1000}
                required
                value={reason}
                onChange={(event) => {
                  setReason(event.target.value);
                }}
              />
            </label>
            <button
              disabled={disabled || reason.trim() === ""}
              onClick={() =>
                void onAction("cancel", reason).catch(() => undefined)
              }
            >
              {ar ? "تأكيد الإلغاء" : "Confirm cancellation"}
            </button>
          </span>
        ) : (
          <button
            disabled={disabled}
            onClick={() => {
              setCanceling(true);
            }}
          >
            {ar ? "إلغاء" : "Cancel"}
          </button>
        )
      ) : null}
    </article>
  );
}
function ReceiptEditor({
  ar,
  data,
  order,
  disabled,
  onSave,
}: {
  ar: boolean;
  data: PurchasingWorkspace;
  order: PurchaseOrderView;
  disabled: boolean;
  onSave: (v: ReceiptInput) => Promise<void>;
}) {
  const open = order.lines.filter(
    (l) =>
      outstandingQuantity(l) !== "0" && outstandingQuantity(l) !== "0.0000",
  );
  const submit = async (e: SyntheticEvent<HTMLFormElement>) => {
    e.preventDefault();
    const f = e.currentTarget,
      v = new FormData(f);
    const supplierDeliveryReference = field(v, "reference");
    const lotNumber = field(v, "lotNumber");
    const lotExpiry = field(v, "lotExpiry");
    await onSave({
      locationId: field(v, "locationId"),
      receiptNumber: field(v, "receiptNumber"),
      ...(supplierDeliveryReference === ""
        ? {}
        : { supplierDeliveryReference }),
      lines: [
        {
          purchaseOrderLineId: field(v, "lineId"),
          quantity: field(v, "quantity"),
          ...(lotNumber === "" ? {} : { lotNumber }),
          ...(lotExpiry === "" ? {} : { lotExpiry }),
        },
      ],
    });
  };
  return (
    <>
      <h2>{ar ? "استلام جزئي أو كامل" : "Partial or full goods receipt"}</h2>
      <p>
        {order.orderNumber} · {order.status}
      </p>
      <form onSubmit={(e) => void submit(e).catch(() => undefined)}>
        <Select
          name="locationId"
          label={ar ? "وجهة المخزون" : "Inventory destination"}
          options={data.locations.map((x) => [
            x.id,
            `${x.code} — ${ar ? x.nameAr : x.nameEn}`,
          ])}
        />
        <Input
          name="receiptNumber"
          label={ar ? "رقم الإيصال" : "Receipt number"}
        />
        <Input
          optional
          name="reference"
          label={ar ? "مرجع المورد" : "Supplier reference"}
        />
        <Select
          name="lineId"
          label={ar ? "سطر الأمر" : "PO line"}
          options={open.map((x) => [
            x.id,
            `${itemName(data, x.inventoryItemId, ar)} — ${outstandingQuantity(x)} ${ar ? "متبقٍ" : "remaining"}`,
          ])}
        />
        <Input
          decimal
          name="quantity"
          label={ar ? "الكمية المستلمة" : "Received quantity"}
        />
        <Input
          optional
          name="lotNumber"
          label={ar ? "رقم الدفعة" : "Lot number"}
        />
        <Input
          optional
          type="date"
          name="lotExpiry"
          label={ar ? "انتهاء الدفعة" : "Lot expiry"}
        />
        <button disabled={disabled || open.length === 0}>
          {ar ? "ترحيل إلى المخزون" : "Post to inventory"}
        </button>
      </form>
    </>
  );
}
function Receipts({ ar, data }: { ar: boolean; data: PurchasingWorkspace }) {
  return (
    <>
      <h2>{ar ? "إيصالات البضاعة" : "Goods receipts"}</h2>
      <ul>
        {data.receipts.map((r) => (
          <li key={r.id}>
            <Link to={`/purchasing/goods-receipts/${r.id}`}>
              {r.receiptNumber}
            </Link>{" "}
            — {r.totalQuantity} — {locationName(data, r.locationId, ar)}
          </li>
        ))}
      </ul>
    </>
  );
}
function ReceiptDetail({
  ar,
  data,
  receipt,
}: {
  ar: boolean;
  data: PurchasingWorkspace;
  receipt: GoodsReceiptView;
}) {
  return (
    <article>
      <h2>{receipt.receiptNumber}</h2>
      <p>
        {receipt.status} · {locationName(data, receipt.locationId, ar)} ·{" "}
        {receipt.receivedAt}
      </p>
      <p>
        {ar ? "إجمالي الكمية" : "Total quantity"}: {receipt.totalQuantity}
      </p>
      <p>
        {ar
          ? "تم ترحيل حركة مخزون غير قابلة للتعديل لكل سطر."
          : "An immutable inventory receipt movement was posted for every line."}
      </p>
    </article>
  );
}
function Input({
  label,
  name,
  initial,
  optional = false,
  type = "text",
  decimal = false,
}: {
  label: string;
  name: string;
  initial?: string | undefined;
  optional?: boolean;
  type?: string;
  decimal?: boolean;
}) {
  return (
    <label>
      {label}
      <input
        defaultValue={initial}
        inputMode={decimal ? "decimal" : undefined}
        name={name}
        required={!optional}
        step={decimal ? "0.0001" : undefined}
        type={decimal ? "number" : type}
      />
    </label>
  );
}
function Select({
  label,
  name,
  options,
  initial,
}: {
  label: string;
  name: string;
  options: readonly (readonly [string, string])[];
  initial?: string | undefined;
}) {
  return (
    <label>
      {label}
      <select defaultValue={initial ?? ""} name={name} required>
        <option disabled value="">
          Select
        </option>
        {options.map(([id, label]) => (
          <option key={id} value={id}>
            {label}
          </option>
        ))}
      </select>
    </label>
  );
}
const supplierName = (d: PurchasingWorkspace, id: string, ar: boolean) => {
  const v = d.suppliers.find((x) => x.id === id);
  return v ? (ar ? v.nameAr : v.nameEn) : id;
};
const itemName = (d: PurchasingWorkspace, id: string, ar: boolean) => {
  const v = d.items.find((x) => x.id === id);
  return v ? (ar ? v.nameAr : v.nameEn) : id;
};
const locationName = (d: PurchasingWorkspace, id: string, ar: boolean) => {
  const v = d.locations.find((x) => x.id === id);
  return v ? (ar ? v.nameAr : v.nameEn) : id;
};
const money = (value: string, currency: string, ar: boolean) =>
  formatCurrencyAmount(value, currency, ar ? "ar" : "en");
const field = (values: FormData, name: string) => {
  const value = values.get(name);
  return typeof value === "string" ? value : "";
};
export default PurchasingRuntimePage;
