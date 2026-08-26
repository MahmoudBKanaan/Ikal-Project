import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { collectionContent } from "@shared/api/adapters/collection";

export interface SaudiLocationOption {
  readonly id: string;
  readonly cityId?: string;
  readonly nameAr: string;
  readonly nameEn: string;
}

const adapt = (value: unknown): SaudiLocationOption => {
  const row = value as Record<string, unknown>;
  return Object.freeze({
    id: String(row["id"] ?? ""),
    ...(typeof row["cityId"] === "string" ? { cityId: row["cityId"] } : {}),
    nameAr: String(row["nameAr"] ?? row["name"] ?? ""),
    nameEn: String(row["nameEn"] ?? row["name"] ?? ""),
  });
};

const adaptList = (value: unknown) => {
  const content = collectionContent(value);
  if (!Array.isArray(content)) throw new TypeError("Invalid location list");
  return Object.freeze(content.map(adapt));
};

export async function loadSaudiCities(locale: ApiLocale, signal?: AbortSignal) {
  const query = new URLSearchParams({ page: "0", size: "200" });
  return (await apiRequest({
    operationKey: "locations.cities",
    path: generatedOperationPath("cities", { query }),
    locale,
    parseData: adaptList,
    retryMode: "safe-read",
    ...(signal === undefined ? {} : { signal }),
  })).data;
}

export async function loadSaudiNeighborhoods(locale: ApiLocale, cityId: string, signal?: AbortSignal) {
  const query = new URLSearchParams({ page: "0", size: "200" });
  return (await apiRequest({
    operationKey: "locations.neighborhoods",
    path: generatedOperationPath("neighborhoods", { path: { cityId }, query }),
    locale,
    parseData: adaptList,
    retryMode: "safe-read",
    ...(signal === undefined ? {} : { signal }),
  })).data;
}
