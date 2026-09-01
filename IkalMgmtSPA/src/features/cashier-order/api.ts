import { apiRequest, dangerousApiMutation } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import type {
  CashierMenu,
  CashierMenuCategory,
  CashierMenuItem,
  CashierMenuOption,
  CashierSelectionGroup,
  CashierPaymentMethod,
  CreatedCashierOrder,
} from "./model";

const object = (value: unknown, label: string): Record<string, unknown> => {
  if (typeof value !== "object" || value === null || Array.isArray(value)) {
    throw new TypeError(`${label} must be an object`);
  }
  return value as Record<string, unknown>;
};
const text = (value: unknown, label: string): string => {
  if (typeof value !== "string" || value.length === 0)
    throw new TypeError(`${label} must be text`);
  return value;
};
const integer = (value: unknown, label: string): number => {
  if (!Number.isSafeInteger(value) || (value as number) < 0)
    throw new TypeError(`${label} must be a non-negative integer`);
  return value as number;
};
const nullableText = (value: unknown, label: string): string | null =>
  value === null || value === undefined ? null : text(value, label);
const array = (value: unknown, label: string): unknown[] => {
  if (!Array.isArray(value)) throw new TypeError(`${label} must be an array`);
  return value;
};

function option(value: unknown, label: string): CashierMenuOption {
  const data = object(value, label);
  return Object.freeze({
    id: text(data["id"], `${label}.id`),
    name: text(data["name"], `${label}.name`),
    priceDelta: text(data["priceDelta"], `${label}.priceDelta`),
    ...(typeof data["defaultOption"] === "boolean"
      ? { defaultOption: data["defaultOption"] }
      : {}),
  });
}

function group(
  value: unknown,
  label: string,
  optionsKey: "modifiers" | "options",
): CashierSelectionGroup {
  const data = object(value, label);
  const required = data["required"];
  if (typeof required !== "boolean")
    throw new TypeError(`${label}.required must be boolean`);
  return Object.freeze({
    id: text(data["id"], `${label}.id`),
    name: text(data["name"], `${label}.name`),
    required,
    minSelections: integer(data["minSelections"], `${label}.minSelections`),
    maxSelections: integer(data["maxSelections"], `${label}.maxSelections`),
    options: Object.freeze(
      array(data[optionsKey], `${label}.${optionsKey}`).map((entry, index) =>
        option(entry, `${label}.${optionsKey}[${String(index)}]`),
      ),
    ),
  });
}

function menuItem(value: unknown, index: number): CashierMenuItem {
  const label = `menu.items[${String(index)}]`;
  const data = object(value, label);
  return Object.freeze({
    id: text(data["id"], `${label}.id`),
    categoryId: text(data["categoryId"], `${label}.categoryId`),
    name: text(data["name"], `${label}.name`),
    description: nullableText(data["description"], `${label}.description`),
    imageUrl: nullableText(data["imageUrl"], `${label}.imageUrl`),
    price: text(data["price"], `${label}.price`),
    currency: text(data["currency"], `${label}.currency`),
    modifierGroups: Object.freeze(
      array(data["modifierGroups"], `${label}.modifierGroups`).map(
        (entry, groupIndex) =>
          group(
            entry,
            `${label}.modifierGroups[${String(groupIndex)}]`,
            "modifiers",
          ),
      ),
    ),
    specifications: Object.freeze(
      array(data["specifications"], `${label}.specifications`).map(
        (entry, groupIndex) =>
          group(
            entry,
            `${label}.specifications[${String(groupIndex)}]`,
            "options",
          ),
      ),
    ),
  });
}

function parseMenu(value: unknown): CashierMenu {
  const data = object(value, "menu");
  return Object.freeze({
    brandId: text(data["brandId"], "menu.brandId"),
    outletId: text(data["outletId"], "menu.outletId"),
    salesChannelId: text(data["salesChannelId"], "menu.salesChannelId"),
    categories: Object.freeze(
      array(data["categories"], "menu.categories").map((entry, index) => {
        const category = object(entry, `menu.categories[${String(index)}]`);
        const sortOrder = category["sortOrder"];
        const result: CashierMenuCategory = Object.freeze({
          id: text(category["id"], "category.id"),
          name: text(category["name"], "category.name"),
          iconUrl: nullableText(category["iconUrl"], "category.iconUrl"),
          sortOrder:
            sortOrder === null || sortOrder === undefined
              ? null
              : integer(sortOrder, "category.sortOrder"),
        });
        return result;
      }),
    ),
    items: Object.freeze(array(data["items"], "menu.items").map(menuItem)),
  });
}

export function parseCashierOrderResponse(value: unknown): CreatedCashierOrder {
  const data = object(value, "order");
  const paymentValue = data["payment"];
  const payment =
    paymentValue === null || paymentValue === undefined
      ? null
      : (() => {
          const record = object(paymentValue, "order.payment");
          return Object.freeze({
            id: text(record["id"], "order.payment.id"),
            method: text(record["method"], "order.payment.method"),
            status: text(record["status"], "order.payment.status"),
            amount: text(record["amount"], "order.payment.amount"),
            currency: text(record["currency"], "order.payment.currency"),
          });
        })();
  const billPrintValue = data["billPrint"];
  const billPrint =
    billPrintValue === null || billPrintValue === undefined
      ? null
      : (() => {
          const record = object(billPrintValue, "order.billPrint");
          const status = text(record["status"], "order.billPrint.status");
          if (
            !["QUEUED", "RETRYING", "PRINTED", "WAITING_FOR_PRINTER"].includes(
              status,
            )
          ) {
            throw new TypeError("order.billPrint.status is invalid");
          }
          return Object.freeze({
            jobId: text(record["jobId"], "order.billPrint.jobId"),
            status: status as NonNullable<
              CreatedCashierOrder["billPrint"]
            >["status"],
            printerName: nullableText(
              record["printerName"],
              "order.billPrint.printerName",
            ),
          });
        })();
  return Object.freeze({
    id: text(data["id"], "order.id"),
    orderNumber: text(data["orderNumber"], "order.orderNumber"),
    status: text(data["status"], "order.status"),
    subtotal: text(data["subtotal"], "order.subtotal"),
    discountTotal: text(data["discountTotal"], "order.discountTotal"),
    taxTotal: text(data["taxTotal"], "order.taxTotal"),
    grandTotal: text(data["grandTotal"], "order.grandTotal"),
    currency: text(data["currency"], "order.currency"),
    payment,
    billPrint,
  });
}

export async function loadCashierMenu(
  locale: ApiLocale,
  outletId: string,
  signal?: AbortSignal,
): Promise<CashierMenu> {
  return (
    await apiRequest({
      operationKey: "orders.cashier-menu",
      path: generatedOperationPath("getCashierMenu", {
        query: { outletId, locale },
      }),
      locale,
      parseData: parseMenu,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function createCashierOrder(
  locale: ApiLocale,
  request: Readonly<
    Record<string, unknown> & { readonly paymentMethod: CashierPaymentMethod }
  >,
  idempotencyKey: string,
): Promise<CreatedCashierOrder> {
  return (
    await dangerousApiMutation({
      operationKey: "orders.cashier-create",
      path: generatedOperationPath("createCashierOrder"),
      locale,
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(request),
      parseData: parseCashierOrderResponse,
      replayProtection: { kind: "idempotency-key", value: idempotencyKey },
    })
  ).data;
}
