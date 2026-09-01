import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { collectionContent } from "@shared/api/adapters/collection";
import {
  adaptManagedOutlet,
  adaptOutletHours,
  adaptServiceArea,
  type ManagedOutlet,
  type OutletHours,
} from "./model";

export interface OutletWriteRequest {
  readonly ikalCompanyId?: string;
  readonly brandId: string;
  readonly legalEntityId?: string | null;
  readonly clearLegalEntity?: boolean;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly outletType: string;
  readonly city?: string | null;
  readonly cityId?: string | null;
  readonly neighborhoodId?: string | null;
  readonly addressEn?: string | null;
  readonly addressAr?: string | null;
  readonly latitude?: string | null;
  readonly longitude?: string | null;
  readonly defaultOutlet?: boolean;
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
  method: "POST" | "PATCH" | "PUT",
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

export async function loadManagedOutlets(
  locale: ApiLocale,
  companyId: string,
  filters: {
    readonly brandId?: string;
    readonly legalEntityId?: string;
    readonly city?: string;
  },
  signal?: AbortSignal,
): Promise<readonly ManagedOutlet[]> {
  const query = new URLSearchParams({ ikalCompanyId: companyId });
  if (filters.brandId) query.set("brandId", filters.brandId);
  if (filters.legalEntityId) query.set("legalEntityId", filters.legalEntityId);
  if (filters.city) query.set("city", filters.city);
  return (
    await apiRequest({
      operationKey: "outlets.search",
      path: generatedOperationPath("searchOutlets", { query }),
      locale,
      parseData: (value) => list(value, adaptManagedOutlet),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export function createManagedOutlet(
  locale: ApiLocale,
  request: OutletWriteRequest,
) {
  return write(
    locale,
    "outlets.create",
    generatedOperationPath("createOutlet"),
    "POST",
    adaptManagedOutlet,
    request,
  );
}

export function updateManagedOutlet(
  locale: ApiLocale,
  id: string,
  request: OutletWriteRequest,
) {
  return write(
    locale,
    "outlets.update",
    generatedOperationPath("updateOutlet", { path: { id } }),
    "PATCH",
    adaptManagedOutlet,
    request,
  );
}

export function activateManagedOutlet(locale: ApiLocale, id: string) {
  return write(
    locale,
    "outlets.activate",
    generatedOperationPath("activateOutlet", { path: { id } }),
    "POST",
    adaptManagedOutlet,
  );
}

export function deactivateManagedOutlet(
  locale: ApiLocale,
  id: string,
  reason: string,
) {
  return write(
    locale,
    "outlets.deactivate",
    generatedOperationPath("deactivateOutlet", { path: { id } }),
    "POST",
    adaptManagedOutlet,
    { reason },
  );
}

export async function loadOutletHours(
  locale: ApiLocale,
  id: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "outlets.hours.read",
      path: generatedOperationPath("getHours", { path: { id } }),
      locale,
      parseData: adaptOutletHours,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export function saveOutletHours(
  locale: ApiLocale,
  id: string,
  hours: OutletHours,
) {
  return write(
    locale,
    "outlets.hours.replace",
    generatedOperationPath("replaceHours", { path: { id } }),
    "PUT",
    adaptOutletHours,
    hours,
  );
}

export async function loadServiceAreas(
  locale: ApiLocale,
  id: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "outlets.service-areas.list",
      path: generatedOperationPath("listServiceAreas", { path: { id } }),
      locale,
      parseData: (value) => list(value, adaptServiceArea),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export function createServiceArea(
  locale: ApiLocale,
  id: string,
  request: {
    readonly nameEn: string;
    readonly nameAr: string;
    readonly cityId: string | null;
    readonly neighborhoodId: string | null;
    readonly areaType: "CITY" | "RADIUS" | "POLYGON";
    readonly radiusKm: string | null;
    readonly centerLatitude: string | null;
    readonly centerLongitude: string | null;
    readonly geoJson: string | null;
    readonly deliveryFee: string;
    readonly minimumOrderAmount: string;
  },
) {
  return write(
    locale,
    "outlets.service-areas.create",
    generatedOperationPath("createServiceArea", { path: { id } }),
    "POST",
    adaptServiceArea,
    {
      ...request,
      city: null,
      pickupEnabled: true,
      deliveryEnabled: true,
      status: "ACTIVE",
    },
  );
}

export function deleteServiceArea(
  locale: ApiLocale,
  outletId: string,
  areaId: string,
) {
  return apiRequest({
    operationKey: "outlets.service-areas.delete",
    path: generatedOperationPath("deleteServiceArea", {
      path: { id: outletId, areaId },
    }),
    locale,
    method: "DELETE",
    parseData: () => undefined,
    retryMode: "none",
  });
}
