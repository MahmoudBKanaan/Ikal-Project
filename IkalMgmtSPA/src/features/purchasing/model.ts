import type { ApiLocale } from "@shared/api/contracts/api-response";
import { collectionContent } from "@shared/api/adapters/collection";
import { createScopedQueryKeyFactory } from "@shared/api/query-key-factory";
import type { CurrentScope } from "@shared/scope/current-scope";

export type PurchaseOrderStatus =
  | "DRAFT"
  | "SUBMITTED"
  | "APPROVED"
  | "PARTIALLY_RECEIVED"
  | "RECEIVED"
  | "CANCELED";

export interface SupplierView {
  readonly id: string;
  readonly legalEntityId: string;
  readonly code: string;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly contactName: string | null;
  readonly contactEmail: string | null;
  readonly contactPhone: string | null;
  readonly taxReference: string | null;
  readonly status: "ACTIVE" | "INACTIVE";
}
export interface PurchaseOrderLineView {
  readonly id: string;
  readonly lineNumber: number;
  readonly inventoryItemId: string;
  readonly quantity: string;
  readonly receivedQuantity: string;
  readonly unitPrice: string;
  readonly taxRate: string;
  readonly subtotal: string;
  readonly taxAmount: string;
  readonly total: string;
}
export interface PurchaseOrderView {
  readonly id: string;
  readonly legalEntityId: string;
  readonly supplierId: string;
  readonly orderNumber: string;
  readonly status: PurchaseOrderStatus;
  readonly currency: string;
  readonly subtotal: string;
  readonly taxTotal: string;
  readonly grandTotal: string;
  readonly orderDate: string;
  readonly expectedDate: string | null;
  readonly notes: string | null;
  readonly submittedAt: string | null;
  readonly approvedAt: string | null;
  readonly cancellationReason: string | null;
  readonly lines: readonly PurchaseOrderLineView[];
}
export interface GoodsReceiptLineView {
  readonly id: string;
  readonly purchaseOrderLineId: string;
  readonly inventoryItemId: string;
  readonly inventoryLotId: string | null;
  readonly quantity: string;
}
export interface GoodsReceiptView {
  readonly id: string;
  readonly purchaseOrderId: string;
  readonly locationId: string;
  readonly receiptNumber: string;
  readonly status: string;
  readonly supplierDeliveryReference: string | null;
  readonly receivedAt: string;
  readonly totalQuantity: string;
  readonly lines: readonly GoodsReceiptLineView[];
}
export interface LookupView {
  readonly id: string;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly code: string;
}
export interface PurchasingWorkspace {
  readonly suppliers: readonly SupplierView[];
  readonly orders: readonly PurchaseOrderView[];
  readonly receipts: readonly GoodsReceiptView[];
  readonly items: readonly LookupView[];
  readonly locations: readonly LookupView[];
}

// Values are length-bounded by the API contract before persistence.
// eslint-disable-next-line security/detect-unsafe-regex
const decimalPattern = /^-?(?:0|[1-9]\d*)(?:\.\d{1,4})?$/u;
const obj = (v: unknown, n: string): Record<string, unknown> => {
  if (typeof v !== "object" || v === null || Array.isArray(v))
    throw new TypeError(`${n} must be an object`);
  return v as Record<string, unknown>;
};
const text = (v: unknown, n: string): string => {
  if (typeof v !== "string" || v.trim() === "")
    throw new TypeError(`${n} must be text`);
  return v;
};
const optional = (v: unknown, n: string): string | null =>
  v === null || v === undefined ? null : text(v, n);
const decimal = (v: unknown, n: string): string => {
  const value = text(v, n);
  if (!decimalPattern.test(value))
    throw new TypeError(`${n} must be an exact decimal string`);
  return value;
};
const array = (v: unknown, n: string): readonly unknown[] => {
  const content = collectionContent(v);
  if (!Array.isArray(content)) throw new TypeError(`${n} must be an array`);
  return content;
};
const status = (v: unknown): PurchaseOrderStatus => {
  const value = text(v, "order.status") as PurchaseOrderStatus;
  if (
    ![
      "DRAFT",
      "SUBMITTED",
      "APPROVED",
      "PARTIALLY_RECEIVED",
      "RECEIVED",
      "CANCELED",
    ].includes(value)
  )
    throw new TypeError("unknown purchase order status");
  return value;
};

export const adaptSuppliers = (v: unknown): readonly SupplierView[] =>
  array(v, "suppliers").map((entry) => {
    const x = obj(entry, "supplier");
    return Object.freeze({
      id: text(x["id"], "supplier.id"),
      legalEntityId: text(x["legalEntityId"], "supplier.legalEntityId"),
      code: text(x["code"], "supplier.code"),
      nameEn: text(x["nameEn"], "supplier.nameEn"),
      nameAr: text(x["nameAr"], "supplier.nameAr"),
      contactName: optional(x["contactName"], "supplier.contactName"),
      contactEmail: optional(x["contactEmail"], "supplier.contactEmail"),
      contactPhone: optional(x["contactPhone"], "supplier.contactPhone"),
      taxReference: optional(x["taxReference"], "supplier.taxReference"),
      status: text(x["status"], "supplier.status") as "ACTIVE" | "INACTIVE",
    });
  });
const adaptLine = (entry: unknown): PurchaseOrderLineView => {
  const x = obj(entry, "order line");
  return Object.freeze({
    id: text(x["id"], "line.id"),
    lineNumber: Number(x["lineNumber"]),
    inventoryItemId: text(x["inventoryItemId"], "line.inventoryItemId"),
    quantity: decimal(x["quantity"], "line.quantity"),
    receivedQuantity: decimal(x["receivedQuantity"], "line.receivedQuantity"),
    unitPrice: decimal(x["unitPrice"], "line.unitPrice"),
    taxRate: decimal(x["taxRate"], "line.taxRate"),
    subtotal: decimal(x["subtotal"], "line.subtotal"),
    taxAmount: decimal(x["taxAmount"], "line.taxAmount"),
    total: decimal(x["total"], "line.total"),
  });
};
const adaptOrder = (entry: unknown): PurchaseOrderView => {
  const x = obj(entry, "purchase order");
  return Object.freeze({
    id: text(x["id"], "order.id"),
    legalEntityId: text(x["legalEntityId"], "order.legalEntityId"),
    supplierId: text(x["supplierId"], "order.supplierId"),
    orderNumber: text(x["orderNumber"], "order.orderNumber"),
    status: status(x["status"]),
    currency: text(x["currency"], "order.currency"),
    subtotal: decimal(x["subtotal"], "order.subtotal"),
    taxTotal: decimal(x["taxTotal"], "order.taxTotal"),
    grandTotal: decimal(x["grandTotal"], "order.grandTotal"),
    orderDate: text(x["orderDate"], "order.orderDate"),
    expectedDate: optional(x["expectedDate"], "order.expectedDate"),
    notes: optional(x["notes"], "order.notes"),
    submittedAt: optional(x["submittedAt"], "order.submittedAt"),
    approvedAt: optional(x["approvedAt"], "order.approvedAt"),
    cancellationReason: optional(
      x["cancellationReason"],
      "order.cancellationReason",
    ),
    lines: array(x["lines"], "order.lines").map(adaptLine),
  });
};
export const adaptOrders = (v: unknown): readonly PurchaseOrderView[] =>
  array(v, "orders").map(adaptOrder);
export const adaptOrderDetail = (v: unknown): PurchaseOrderView =>
  adaptOrder(v);
const adaptReceipt = (entry: unknown): GoodsReceiptView => {
  const x = obj(entry, "goods receipt");
  return Object.freeze({
    id: text(x["id"], "receipt.id"),
    purchaseOrderId: text(x["purchaseOrderId"], "receipt.purchaseOrderId"),
    locationId: text(x["locationId"], "receipt.locationId"),
    receiptNumber: text(x["receiptNumber"], "receipt.receiptNumber"),
    status: text(x["status"], "receipt.status"),
    supplierDeliveryReference: optional(
      x["supplierDeliveryReference"],
      "receipt.supplierDeliveryReference",
    ),
    receivedAt: text(x["receivedAt"], "receipt.receivedAt"),
    totalQuantity: decimal(x["totalQuantity"], "receipt.totalQuantity"),
    lines: array(x["lines"], "receipt.lines").map((entry) => {
      const l = obj(entry, "receipt line");
      return Object.freeze({
        id: text(l["id"], "receipt line.id"),
        purchaseOrderLineId: text(
          l["purchaseOrderLineId"],
          "receipt line.purchaseOrderLineId",
        ),
        inventoryItemId: text(
          l["inventoryItemId"],
          "receipt line.inventoryItemId",
        ),
        inventoryLotId: optional(
          l["inventoryLotId"],
          "receipt line.inventoryLotId",
        ),
        quantity: decimal(l["quantity"], "receipt line.quantity"),
      });
    }),
  });
};
export const adaptReceipts = (v: unknown): readonly GoodsReceiptView[] =>
  array(v, "receipts").map(adaptReceipt);
export const adaptReceiptDetail = (v: unknown): GoodsReceiptView =>
  adaptReceipt(v);
export const adaptLookups = (v: unknown): readonly LookupView[] =>
  array(v, "lookups").map((entry) => {
    const x = obj(entry, "lookup");
    return Object.freeze({
      id: text(x["id"], "lookup.id"),
      nameEn: text(x["nameEn"], "lookup.nameEn"),
      nameAr: text(x["nameAr"], "lookup.nameAr"),
      code: text(x["code"], "lookup.code"),
    });
  });

export const allowedOrderActions = (value: PurchaseOrderView) =>
  Object.freeze({
    edit: value.status === "DRAFT",
    submit: value.status === "DRAFT",
    approve: value.status === "SUBMITTED",
    cancel: ["DRAFT", "SUBMITTED", "APPROVED"].includes(value.status),
    receive: ["APPROVED", "PARTIALLY_RECEIVED"].includes(value.status),
  });
export const outstandingQuantity = (line: PurchaseOrderLineView): string => {
  const scale = Math.max(
    line.quantity.split(".")[1]?.length ?? 0,
    line.receivedQuantity.split(".")[1]?.length ?? 0,
  );
  const factor = 10n ** BigInt(scale);
  const units = (value: string) => {
    const [whole = "0", fraction = ""] = value.split(".");
    return BigInt(whole) * factor + BigInt(fraction.padEnd(scale, "0"));
  };
  const raw = units(line.quantity) - units(line.receivedQuantity);
  return scale === 0
    ? String(raw)
    : `${String(raw / factor)}.${String(raw % factor).padStart(scale, "0")}`;
};
export const purchasingQueryKey = (scope: CurrentScope, locale: ApiLocale) =>
  createScopedQueryKeyFactory("purchasing", "workspace")(scope, {
    locale,
    resourceId: null,
    filters: Object.freeze({}),
  });
export const purchasingPolicy = Object.freeze({
  serverOwnsTotals: true,
  mutationRetries: false,
  receiptsPostImmutableStock: true,
  clearOnScopeChange: true,
});
