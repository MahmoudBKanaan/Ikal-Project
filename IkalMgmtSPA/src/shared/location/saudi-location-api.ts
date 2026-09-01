import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
export interface SaudiLocationOption {
  readonly id: string;
  readonly cityId: string | null;
  readonly officialCode: string;
  readonly name: string;
  readonly nameAr: string;
  readonly nameEn: string;
}
export interface SaudiLocationPage {
  readonly content: readonly SaudiLocationOption[];
  readonly page: number;
  readonly size: number;
  readonly totalElements: number;
  readonly totalPages: number;
  readonly hasNext: boolean;
  readonly hasPrevious: boolean;
}
const object = (v: unknown) => {
  if (typeof v !== "object" || v === null || Array.isArray(v))
    throw new TypeError("Expected location object");
  return v as Record<string, unknown>;
};
const text = (v: unknown, f: string) => {
  if (typeof v !== "string" || v.length === 0)
    throw new TypeError(`${f} is invalid`);
  return v;
};
const option = (v: unknown): SaudiLocationOption => {
  const x = object(v);
  return Object.freeze({
    id: text(x["id"], "id"),
    cityId: x["cityId"] == null ? null : text(x["cityId"], "cityId"),
    officialCode: text(x["officialCode"], "officialCode"),
    name: text(x["name"], "name"),
    nameAr: text(x["nameAr"], "nameAr"),
    nameEn: text(x["nameEn"], "nameEn"),
  });
};
const page = (v: unknown): SaudiLocationPage => {
  const x = object(v);
  if (!Array.isArray(x["content"])) throw new TypeError("content is invalid");
  return Object.freeze({
    content: Object.freeze(x["content"].map(option)),
    page: Number(x["page"]),
    size: Number(x["size"]),
    totalElements: Number(x["totalElements"]),
    totalPages: Number(x["totalPages"]),
    hasNext: Boolean(x["hasNext"]),
    hasPrevious: Boolean(x["hasPrevious"]),
  });
};
export async function searchSaudiCities(
  locale: ApiLocale,
  query: string,
  pageIndex: number,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "locations.cities.search",
      path: generatedOperationPath("searchSaudiCities", {
        query: { query, page: pageIndex, size: 20 },
      }),
      locale,
      parseData: page,
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}
export async function searchSaudiNeighborhoods(
  locale: ApiLocale,
  cityId: string,
  query: string,
  pageIndex: number,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "locations.neighborhoods.search",
      path: generatedOperationPath("searchSaudiNeighborhoods", {
        path: { cityId },
        query: { query, page: pageIndex, size: 20 },
      }),
      locale,
      parseData: page,
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}
