import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { collectionContent } from "@shared/api/adapters/collection";
import {
  adaptKitchenStation,
  adaptManagedKitchen,
  type KitchenStation,
  type ManagedKitchen,
} from "./model";

export interface KitchenWriteRequest {
  readonly ikalCompanyId?: string;
  readonly outletId: string;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly routingKey: string;
  readonly kitchenType: string;
  readonly capacityLevel?: number | null;
}

function list<T>(value: unknown, adapt: (item: unknown) => T): readonly T[] {
  const content = collectionContent(value);
  if (!Array.isArray(content)) throw new TypeError("Invalid list");
  return Object.freeze(content.map(adapt));
}

async function write<T>(
  locale: ApiLocale,
  operationKey: string,
  path: `/${string}`,
  method: "POST" | "PATCH",
  parseData: (value: unknown) => T,
  body?: unknown,
) {
  return (
    await apiRequest({
      operationKey,
      path,
      locale,
      method,
      ...(body === undefined
        ? {}
        : {
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(body),
          }),
      parseData,
      retryMode: "none",
    })
  ).data;
}

export async function loadManagedKitchens(
  locale: ApiLocale,
  companyId: string,
  outletId?: string,
  signal?: AbortSignal,
): Promise<readonly ManagedKitchen[]> {
  const query = new URLSearchParams({ ikalCompanyId: companyId });
  if (outletId) query.set("outletId", outletId);
  return (
    await apiRequest({
      operationKey: "kitchens.search",
      path: generatedOperationPath("searchKitchens", { query }),
      locale,
      parseData: (value) => list(value, adaptManagedKitchen),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadManagedKitchen(
  locale: ApiLocale,
  id: string,
  signal?: AbortSignal,
): Promise<ManagedKitchen> {
  return (
    await apiRequest({
      operationKey: "kitchens.get",
      path: generatedOperationPath("getKitchen", { path: { id } }),
      locale,
      parseData: adaptManagedKitchen,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export function createManagedKitchen(
  locale: ApiLocale,
  request: KitchenWriteRequest,
) {
  return write(
    locale,
    "kitchens.create",
    generatedOperationPath("createKitchen"),
    "POST",
    adaptManagedKitchen,
    request,
  );
}

export function updateManagedKitchen(
  locale: ApiLocale,
  id: string,
  request: KitchenWriteRequest,
) {
  return write(
    locale,
    "kitchens.update",
    generatedOperationPath("updateKitchen", { path: { id } }),
    "PATCH",
    adaptManagedKitchen,
    request,
  );
}

export function activateManagedKitchen(locale: ApiLocale, id: string) {
  return write(
    locale,
    "kitchens.activate",
    generatedOperationPath("activateKitchen", { path: { id } }),
    "POST",
    adaptManagedKitchen,
  );
}

export function deactivateManagedKitchen(
  locale: ApiLocale,
  id: string,
  reason: string,
) {
  return write(
    locale,
    "kitchens.deactivate",
    generatedOperationPath("deactivateKitchen", { path: { id } }),
    "POST",
    adaptManagedKitchen,
    { reason },
  );
}

export async function loadKitchenStations(
  locale: ApiLocale,
  kitchenId: string,
  signal?: AbortSignal,
): Promise<readonly KitchenStation[]> {
  return (
    await apiRequest({
      operationKey: "kitchens.stations.list",
      path: generatedOperationPath("listStations", { path: { id: kitchenId } }),
      locale,
      parseData: (value) => list(value, adaptKitchenStation),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export function createKitchenStation(
  locale: ApiLocale,
  kitchenId: string,
  request: {
    readonly nameEn: string;
    readonly nameAr: string;
    readonly sortOrder: number;
  },
) {
  return write(
    locale,
    "kitchens.stations.create",
    generatedOperationPath("createStation", { path: { id: kitchenId } }),
    "POST",
    adaptKitchenStation,
    request,
  );
}
