import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import {
  adaptLookups,
  adaptOrderDetail,
  adaptOrders,
  adaptReceiptDetail,
  adaptReceipts,
  adaptSuppliers,
  type PurchasingWorkspace,
} from "./model";

type Operation = Parameters<typeof generatedOperationPath>[0];
const key = () => crypto.randomUUID();
async function read<T>(
  locale: ApiLocale,
  operationId: Operation,
  parseData: (v: unknown) => T,
  path?: Readonly<Record<string, string>>,
  signal?: AbortSignal,
): Promise<T> {
  return (
    await apiRequest({
      operationKey: `purchasing.${operationId}`,
      path: generatedOperationPath(operationId, path ? { path } : undefined),
      locale,
      parseData,
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}
async function write<T>(
  locale: ApiLocale,
  operationId: Operation,
  method: "POST" | "PATCH",
  parseData: (v: unknown) => T,
  body?: unknown,
  path?: Readonly<Record<string, string>>,
): Promise<T> {
  return (
    await apiRequest({
      operationKey: `purchasing.${operationId}`,
      path: generatedOperationPath(operationId, path ? { path } : undefined),
      locale,
      method,
      headers: { "Content-Type": "application/json", "Idempotency-Key": key() },
      ...(body === undefined ? {} : { body: JSON.stringify(body) }),
      parseData,
      retryMode: "none",
    })
  ).data;
}
export async function loadPurchasing(
  locale: ApiLocale,
  signal?: AbortSignal,
): Promise<PurchasingWorkspace> {
  const [suppliers, orders, receipts, items, locations] = await Promise.all([
    read(locale, "searchSuppliers", adaptSuppliers, undefined, signal),
    read(locale, "searchPurchaseOrders", adaptOrders, undefined, signal),
    read(locale, "searchGoodsReceipts", adaptReceipts, undefined, signal),
    read(locale, "searchPurchasingItems", adaptLookups, undefined, signal),
    read(
      locale,
      "searchPurchasingInventoryDestinations",
      adaptLookups,
      undefined,
      signal,
    ),
  ]);
  return Object.freeze({ suppliers, orders, receipts, items, locations });
}
export const getPurchaseOrder = (
  locale: ApiLocale,
  id: string,
  signal?: AbortSignal,
) => read(locale, "getPurchaseOrder", adaptOrderDetail, { id }, signal);
export const getGoodsReceipt = (
  locale: ApiLocale,
  id: string,
  signal?: AbortSignal,
) => read(locale, "getGoodsReceipt", adaptReceiptDetail, { id }, signal);
export interface SupplierInput {
  readonly legalEntityId: string;
  readonly code: string;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly contactName?: string;
  readonly contactEmail?: string;
  readonly contactPhone?: string;
  readonly taxReference?: string;
  readonly status: "ACTIVE" | "INACTIVE";
}
export interface PurchaseOrderInput {
  readonly legalEntityId: string;
  readonly supplierId: string;
  readonly orderNumber: string;
  readonly currency: string;
  readonly orderDate: string;
  readonly expectedDate?: string;
  readonly notes?: string;
  readonly lines: readonly {
    readonly inventoryItemId: string;
    readonly quantity: string;
    readonly unitPrice: string;
    readonly taxRate: string;
  }[];
}
export interface ReceiptInput {
  readonly locationId: string;
  readonly receiptNumber: string;
  readonly supplierDeliveryReference?: string;
  readonly lines: readonly {
    readonly purchaseOrderLineId: string;
    readonly quantity: string;
    readonly lotNumber?: string;
    readonly lotExpiry?: string;
  }[];
}
export const createSupplier = (l: ApiLocale, input: SupplierInput) =>
  write(
    l,
    "createSupplier",
    "POST",
    (v) => {
      const supplier = adaptSuppliers([v]).at(0);
      if (supplier === undefined) throw new TypeError("supplier is missing");
      return supplier;
    },
    input,
  );
export const createOrder = (l: ApiLocale, input: PurchaseOrderInput) =>
  write(l, "createPurchaseOrder", "POST", adaptOrderDetail, input);
export const updateOrder = (
  l: ApiLocale,
  id: string,
  input: PurchaseOrderInput,
) => write(l, "updatePurchaseOrder", "PATCH", adaptOrderDetail, input, { id });
export const submitOrder = (l: ApiLocale, id: string) =>
  write(l, "submitPurchaseOrder", "POST", adaptOrderDetail, undefined, { id });
export const approveOrder = (l: ApiLocale, id: string) =>
  write(l, "approvePurchaseOrder", "POST", adaptOrderDetail, undefined, { id });
export const cancelOrder = (l: ApiLocale, id: string, reason: string) =>
  write(l, "cancelPurchaseOrder", "POST", adaptOrderDetail, { reason }, { id });
export const receiveGoods = (l: ApiLocale, id: string, input: ReceiptInput) =>
  write(l, "receiveGoods", "POST", adaptReceiptDetail, input, { id });
