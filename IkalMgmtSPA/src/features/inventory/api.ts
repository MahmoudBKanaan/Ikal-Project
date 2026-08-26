import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import {
  adaptInventoryBalances,
  adaptInventoryItems,
  adaptInventoryLocations,
  adaptInventoryLots,
  adaptStockCounts,
  adaptStockMovements,
  type InventoryViewModel,
} from "./model";

const jsonHeaders = () => ({
  "Content-Type": "application/json",
  "Idempotency-Key": crypto.randomUUID(),
});

async function read<T>(
  locale: ApiLocale,
  operationId: Parameters<typeof generatedOperationPath>[0],
  parseData: (value: unknown) => T,
  signal?: AbortSignal,
): Promise<T> {
  return (
    await apiRequest({
      operationKey: `inventory.${operationId}`,
      path: generatedOperationPath(operationId),
      locale,
      parseData,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadInventory(
  locale: ApiLocale,
  signal?: AbortSignal,
): Promise<InventoryViewModel> {
  const [items, locations, lots, balances, movements, counts] =
    await Promise.all([
      read(locale, "searchInventoryItems", adaptInventoryItems, signal),
      read(locale, "searchStorageLocations", adaptInventoryLocations, signal),
      read(locale, "searchInventoryLots", adaptInventoryLots, signal),
      read(locale, "getInventoryBalances", adaptInventoryBalances, signal),
      read(locale, "searchStockMovements", adaptStockMovements, signal),
      read(locale, "searchStockCounts", adaptStockCounts, signal),
    ]);
  return Object.freeze({ items, locations, lots, balances, movements, counts });
}

async function mutate(
  locale: ApiLocale,
  operationId: Parameters<typeof generatedOperationPath>[0],
  body?: unknown,
  path?: Readonly<Record<string, string>>,
) {
  await apiRequest({
    operationKey: `inventory.${operationId}`,
    path: generatedOperationPath(
      operationId,
      path === undefined ? undefined : { path },
    ),
    locale,
    method: "POST",
    headers: jsonHeaders(),
    ...(body === undefined ? {} : { body: JSON.stringify(body) }),
    parseData: (value) => value,
    retryMode: "none",
  });
}

export interface AdjustmentInput {
  readonly itemId: string;
  readonly locationId: string;
  readonly lotId: string | null;
  readonly quantityDelta: string;
  readonly reason: string;
}

export function createAdjustment(locale: ApiLocale, input: AdjustmentInput) {
  return mutate(locale, "createStockAdjustment", {
    ...input,
    lotId: input.lotId ?? undefined,
  });
}

export interface TransferInput {
  readonly itemId: string;
  readonly fromLocationId: string;
  readonly toLocationId: string;
  readonly lotId: string | null;
  readonly quantity: string;
  readonly reason: string;
}

export function createTransfer(locale: ApiLocale, input: TransferInput) {
  return mutate(locale, "transferStock", {
    ...input,
    lotId: input.lotId ?? undefined,
  });
}

export function startStockCount(locale: ApiLocale, locationId: string) {
  return mutate(locale, "startStockCount", { locationId });
}

export function recordStockCountLine(
  locale: ApiLocale,
  countId: string,
  input: {
    readonly itemId: string;
    readonly lotId: string | null;
    readonly countedQuantity: string;
  },
) {
  return mutate(
    locale,
    "recordStockCountLine",
    { ...input, lotId: input.lotId ?? undefined },
    { id: countId },
  );
}

export function completeStockCount(locale: ApiLocale, countId: string) {
  return mutate(locale, "completeStockCount", undefined, { id: countId });
}
