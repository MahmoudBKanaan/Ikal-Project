import type { ApiLocale } from "@shared/api/contracts/api-response";
import { collectionContent } from "@shared/api/adapters/collection";
import { createScopedQueryKeyFactory } from "@shared/api/query-key-factory";
import type { CurrentScope } from "@shared/scope/current-scope";
import type {
  InventoryItemView,
  InventoryLocationView,
  InventoryLotView,
} from "@features/inventory/model";

export type WasteStatus = "DRAFT" | "APPROVED" | "REJECTED";
export type WasteAction = "UPDATE" | "APPROVE" | "REJECT";

export interface WasteEventView {
  readonly id: string;
  readonly locationId: string;
  readonly itemId: string;
  readonly lotId: string | null;
  readonly quantity: string;
  readonly reasonCode: string;
  readonly reasonNotes: string | null;
  readonly unitCost: string;
  readonly totalCost: string;
  readonly currency: string;
  readonly evidenceFileId: string | null;
  readonly occurredAt: string;
  readonly status: WasteStatus;
  readonly approvedBy: string | null;
  readonly approvedAt: string | null;
  readonly rejectedBy: string | null;
  readonly rejectedAt: string | null;
  readonly rejectionReason: string | null;
  readonly stockMovementId: string | null;
  readonly allowedActions: readonly WasteAction[];
}

export interface WasteWorkspace {
  readonly events: readonly WasteEventView[];
  readonly selected: WasteEventView | null;
  readonly items: readonly InventoryItemView[];
  readonly locations: readonly InventoryLocationView[];
  readonly lots: readonly InventoryLotView[];
}

// The expression is fully anchored and receives bounded API decimal fields.
// eslint-disable-next-line security/detect-unsafe-regex
const decimalPattern = /^(?:0|[1-9]\d*)(?:\.\d{1,4})?$/u;
const object = (value: unknown, name: string): Record<string, unknown> => {
  if (typeof value !== "object" || value === null || Array.isArray(value))
    throw new TypeError(`${name} must be an object`);
  return value as Record<string, unknown>;
};
const text = (value: unknown, name: string): string => {
  if (typeof value !== "string" || value.trim() === "")
    throw new TypeError(`${name} must be text`);
  return value;
};
const optional = (value: unknown, name: string): string | null =>
  value === null || value === undefined ? null : text(value, name);
const decimal = (value: unknown, name: string): string => {
  const parsed = text(value, name);
  if (!decimalPattern.test(parsed))
    throw new TypeError(`${name} must be an exact decimal string`);
  return parsed;
};
const status = (value: unknown): WasteStatus => {
  const parsed = text(value, "waste.status");
  if (!["DRAFT", "APPROVED", "REJECTED"].includes(parsed))
    throw new TypeError("waste.status is invalid");
  return parsed as WasteStatus;
};

export function adaptWasteEvent(value: unknown): WasteEventView {
  const item = object(value, "waste event");
  const rawActions = item["allowedActions"];
  if (!Array.isArray(rawActions))
    throw new TypeError("waste.allowedActions must be an array");
  const allowedActions: WasteAction[] = rawActions.map((action: unknown) => {
    if (action !== "UPDATE" && action !== "APPROVE" && action !== "REJECT")
      throw new TypeError("waste.allowedActions contains an unknown action");
    return action;
  });
  return Object.freeze({
    id: text(item["id"], "waste.id"),
    locationId: text(item["locationId"], "waste.locationId"),
    itemId: text(item["itemId"], "waste.itemId"),
    lotId: optional(item["lotId"], "waste.lotId"),
    quantity: decimal(item["quantity"], "waste.quantity"),
    reasonCode: text(item["reasonCode"], "waste.reasonCode"),
    reasonNotes: optional(item["reasonNotes"], "waste.reasonNotes"),
    unitCost: decimal(item["unitCost"], "waste.unitCost"),
    totalCost: decimal(item["totalCost"], "waste.totalCost"),
    currency: text(item["currency"], "waste.currency"),
    evidenceFileId: optional(item["evidenceFileId"], "waste.evidenceFileId"),
    occurredAt: text(item["occurredAt"], "waste.occurredAt"),
    status: status(item["status"]),
    approvedBy: optional(item["approvedBy"], "waste.approvedBy"),
    approvedAt: optional(item["approvedAt"], "waste.approvedAt"),
    rejectedBy: optional(item["rejectedBy"], "waste.rejectedBy"),
    rejectedAt: optional(item["rejectedAt"], "waste.rejectedAt"),
    rejectionReason: optional(item["rejectionReason"], "waste.rejectionReason"),
    stockMovementId: optional(item["stockMovementId"], "waste.stockMovementId"),
    allowedActions: Object.freeze(allowedActions),
  });
}

export function adaptWasteEvents(value: unknown): readonly WasteEventView[] {
  const content = collectionContent(value);
  if (!Array.isArray(content))
    throw new TypeError("waste queue must be an array");
  return Object.freeze(content.map(adaptWasteEvent));
}

export const wasteQueryKey = (
  scope: CurrentScope,
  locale: ApiLocale,
  resourceId: string | null,
) =>
  createScopedQueryKeyFactory("waste", "events")(scope, {
    locale,
    resourceId,
    filters: Object.freeze({}),
  });
