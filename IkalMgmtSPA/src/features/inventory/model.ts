import type { ApiLocale } from "@shared/api/contracts/api-response";
import { collectionContent } from "@shared/api/adapters/collection";
import {
  parseUtcInstant,
  type UtcInstant,
} from "@shared/api/adapters/date-time";
import { createScopedQueryKeyFactory } from "@shared/api/query-key-factory";
import type { CurrentScope } from "@shared/scope/current-scope";

export type InventorySection =
  "items" | "locations" | "lots" | "balances" | "movements" | "counts";

export interface InventoryItemView {
  readonly id: string;
  readonly productVariantId: string;
  readonly code: string;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly baseUnit: string;
  readonly reorderLevel: string;
  readonly status: string;
}

export interface InventoryLocationView {
  readonly id: string;
  readonly outletId: string | null;
  readonly kitchenId: string | null;
  readonly code: string;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly locationType: string;
  readonly status: string;
}

export interface InventoryLotView {
  readonly id: string;
  readonly itemId: string;
  readonly lotNumber: string;
  readonly expiryDate: string | null;
  readonly supplierId: string | null;
  readonly status: string;
}

export interface InventoryBalanceView {
  readonly locationId: string;
  readonly itemId: string;
  readonly lotId: string | null;
  readonly quantity: string;
}

export interface StockMovementView {
  readonly id: string;
  readonly locationId: string;
  readonly itemId: string;
  readonly lotId: string | null;
  readonly type: string;
  readonly quantityDelta: string;
  readonly sourceType: string;
  readonly sourceId: string | null;
  readonly transferId: string | null;
  readonly reason: string | null;
  readonly occurredAt: UtcInstant;
  readonly actorUserId: string;
}

export interface StockCountLineView {
  readonly id: string;
  readonly itemId: string;
  readonly lotId: string | null;
  readonly expectedQuantity: string;
  readonly countedQuantity: string;
  readonly varianceQuantity: string;
}

export interface StockCountView {
  readonly id: string;
  readonly locationId: string;
  readonly status: string;
  readonly startedAt: UtcInstant;
  readonly completedAt: UtcInstant | null;
  readonly varianceTotal: string;
  readonly lines: readonly StockCountLineView[];
}

export interface InventoryViewModel {
  readonly items: readonly InventoryItemView[];
  readonly locations: readonly InventoryLocationView[];
  readonly lots: readonly InventoryLotView[];
  readonly balances: readonly InventoryBalanceView[];
  readonly movements: readonly StockMovementView[];
  readonly counts: readonly StockCountView[];
}

// The expression is fully anchored and its input comes from bounded form/API fields.
// eslint-disable-next-line security/detect-unsafe-regex
const decimalPattern = /^-?(?:0|[1-9]\d*)(?:\.\d{1,4})?$/u;

function record(value: unknown, name: string): Record<string, unknown> {
  if (typeof value !== "object" || value === null || Array.isArray(value)) {
    throw new TypeError(`${name} must be an object`);
  }
  return value as Record<string, unknown>;
}

function text(value: unknown, name: string): string {
  if (typeof value !== "string" || value.trim() === "") {
    throw new TypeError(`${name} must be a non-empty string`);
  }
  return value;
}

function optionalText(value: unknown, name: string): string | null {
  return value === null || value === undefined ? null : text(value, name);
}

function decimal(value: unknown, name: string): string {
  const parsed = text(value, name);
  if (!decimalPattern.test(parsed))
    throw new TypeError(`${name} must be an exact decimal string`);
  return parsed;
}

function list(value: unknown, name: string): readonly unknown[] {
  const content = collectionContent(value);
  if (!Array.isArray(content)) throw new TypeError(`${name} must be an array`);
  return content;
}

export const adaptInventoryItems = (
  value: unknown,
): readonly InventoryItemView[] =>
  list(value, "inventory items").map((entry) => {
    const item = record(entry, "inventory item");
    return Object.freeze({
      id: text(item["id"], "item.id"),
      productVariantId: text(item["productVariantId"], "item.productVariantId"),
      code: text(item["code"], "item.code"),
      nameEn: text(item["nameEn"], "item.nameEn"),
      nameAr: text(item["nameAr"], "item.nameAr"),
      baseUnit: text(item["baseUnit"], "item.baseUnit"),
      reorderLevel: decimal(item["reorderLevel"], "item.reorderLevel"),
      status: text(item["status"], "item.status"),
    });
  });

export const adaptInventoryLocations = (
  value: unknown,
): readonly InventoryLocationView[] =>
  list(value, "inventory locations").map((entry) => {
    const location = record(entry, "inventory location");
    return Object.freeze({
      id: text(location["id"], "location.id"),
      outletId: optionalText(location["outletId"], "location.outletId"),
      kitchenId: optionalText(location["kitchenId"], "location.kitchenId"),
      code: text(location["code"], "location.code"),
      nameEn: text(location["nameEn"], "location.nameEn"),
      nameAr: text(location["nameAr"], "location.nameAr"),
      locationType: text(location["locationType"], "location.locationType"),
      status: text(location["status"], "location.status"),
    });
  });

export const adaptInventoryLots = (
  value: unknown,
): readonly InventoryLotView[] =>
  list(value, "inventory lots").map((entry) => {
    const lot = record(entry, "inventory lot");
    return Object.freeze({
      id: text(lot["id"], "lot.id"),
      itemId: text(lot["itemId"], "lot.itemId"),
      lotNumber: text(lot["lotNumber"], "lot.lotNumber"),
      expiryDate: optionalText(lot["expiryDate"], "lot.expiryDate"),
      supplierId: optionalText(lot["supplierId"], "lot.supplierId"),
      status: text(lot["status"], "lot.status"),
    });
  });

export const adaptInventoryBalances = (
  value: unknown,
): readonly InventoryBalanceView[] =>
  list(value, "inventory balances").map((entry) => {
    const balance = record(entry, "inventory balance");
    return Object.freeze({
      locationId: text(balance["locationId"], "balance.locationId"),
      itemId: text(balance["itemId"], "balance.itemId"),
      lotId: optionalText(balance["lotId"], "balance.lotId"),
      quantity: decimal(balance["quantity"], "balance.quantity"),
    });
  });

export const adaptStockMovements = (
  value: unknown,
): readonly StockMovementView[] =>
  list(value, "stock movements").map((entry) => {
    const movement = record(entry, "stock movement");
    return Object.freeze({
      id: text(movement["id"], "movement.id"),
      locationId: text(movement["locationId"], "movement.locationId"),
      itemId: text(movement["itemId"], "movement.itemId"),
      lotId: optionalText(movement["lotId"], "movement.lotId"),
      type: text(movement["type"], "movement.type"),
      quantityDelta: decimal(
        movement["quantityDelta"],
        "movement.quantityDelta",
      ),
      sourceType: text(movement["sourceType"], "movement.sourceType"),
      sourceId: optionalText(movement["sourceId"], "movement.sourceId"),
      transferId: optionalText(movement["transferId"], "movement.transferId"),
      reason: optionalText(movement["reason"], "movement.reason"),
      occurredAt: parseUtcInstant(movement["occurredAt"]),
      actorUserId: text(movement["actorUserId"], "movement.actorUserId"),
    });
  });

export const adaptStockCounts = (value: unknown): readonly StockCountView[] =>
  list(value, "stock counts").map((entry) => {
    const count = record(entry, "stock count");
    return Object.freeze({
      id: text(count["id"], "count.id"),
      locationId: text(count["locationId"], "count.locationId"),
      status: text(count["status"], "count.status"),
      startedAt: parseUtcInstant(count["startedAt"]),
      completedAt:
        count["completedAt"] === null || count["completedAt"] === undefined
          ? null
          : parseUtcInstant(count["completedAt"]),
      varianceTotal: decimal(count["varianceTotal"], "count.varianceTotal"),
      lines: list(count["lines"], "count.lines").map((entry) => {
        const line = record(entry, "stock count line");
        return Object.freeze({
          id: text(line["id"], "line.id"),
          itemId: text(line["itemId"], "line.itemId"),
          lotId: optionalText(line["lotId"], "line.lotId"),
          expectedQuantity: decimal(
            line["expectedQuantity"],
            "line.expectedQuantity",
          ),
          countedQuantity: decimal(
            line["countedQuantity"],
            "line.countedQuantity",
          ),
          varianceQuantity: decimal(
            line["varianceQuantity"],
            "line.varianceQuantity",
          ),
        });
      }),
    });
  });

export function inventoryQueryKey(scope: CurrentScope, locale: ApiLocale) {
  return createScopedQueryKeyFactory("inventory", "workspace")(scope, {
    locale,
    resourceId: null,
    filters: Object.freeze({}),
  });
}

export const inventoryPolicy = Object.freeze({
  directBalanceEditing: false,
  balancesDerivedFromMovements: true,
  mutationRetries: false,
  adjustmentReasonRequired: true,
  transferReasonRequired: true,
  clearOnScopeChange: true,
});
