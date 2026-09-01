import type { ApiLocale } from "@shared/api/contracts/api-response";
import type { HttpTransport } from "@shared/api/client/transport";
import { apiRequest } from "@shared/api/client/request";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { collectionContent } from "@shared/api/adapters/collection";
import {
  adaptBrandDestination,
  adaptBrandContact,
  adaptManagedBrand,
  adaptManagedBrandSummary,
  type BrandContactDraft,
} from "./model";

export interface BrandWriteRequest {
  readonly ikalCompanyId?: string;
  readonly legalEntityId?: string | null;
  readonly clearLegalEntity?: boolean;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly brandCode?: string;
  readonly brandType: string;
  readonly positioning: string | null;
  readonly descriptionEn: string | null;
  readonly descriptionAr: string | null;
  readonly status?: string;
  readonly statusReason?: string | null;
}

export class BrandsManagementClient {
  constructor(
    private readonly transport: HttpTransport,
    private readonly locale: () => ApiLocale,
  ) {}

  create(request: BrandWriteRequest) {
    return this.write(
      generatedOperationPath("createBrand"),
      "POST",
      {
        ikalCompanyId: request.ikalCompanyId,
        legalEntityId: request.legalEntityId,
        nameEn: request.nameEn,
        nameAr: request.nameAr,
        brandCode: request.brandCode,
        brandType: request.brandType,
        positioning: request.positioning,
        descriptionEn: request.descriptionEn,
        descriptionAr: request.descriptionAr,
      },
      "brands.create",
    );
  }
  update(id: string, request: BrandWriteRequest) {
    return this.write(
      generatedOperationPath("updateBrand", { path: { id } }),
      "PATCH",
      {
        legalEntityId: request.legalEntityId,
        clearLegalEntity: request.clearLegalEntity ?? false,
        nameEn: request.nameEn,
        nameAr: request.nameAr,
        brandType: request.brandType,
        positioning: request.positioning,
        descriptionEn: request.descriptionEn,
        descriptionAr: request.descriptionAr,
        status: request.status,
        statusReason: request.statusReason,
      },
      "brands.update",
    );
  }
  activate(id: string) {
    return this.write(
      generatedOperationPath("activateBrand", { path: { id } }),
      "POST",
      undefined,
      "brands.activate",
    );
  }
  deactivate(id: string, reason: string) {
    return this.write(
      generatedOperationPath("deactivateBrand", { path: { id } }),
      "POST",
      { reason },
      "brands.deactivate",
    );
  }

  private write(
    path: `/${string}`,
    method: "POST" | "PATCH",
    body: unknown,
    operationKey: string,
  ) {
    return this.transport.request({
      operationKey,
      path,
      locale: this.locale(),
      method,
      headers: { "Content-Type": "application/json" },
      ...(body === undefined ? {} : { body: JSON.stringify(body) }),
      parseData: adaptManagedBrand,
      retryMode: "none",
    });
  }
}

export async function loadManagedBrands(
  locale: ApiLocale,
  companyId: string,
  signal?: AbortSignal,
) {
  const summaries = (
    await apiRequest({
      operationKey: "brands.search",
      path: generatedOperationPath("searchBrands", {
        query: { ikalCompanyId: companyId },
      }),
      locale,
      parseData: (value) => {
        const content = collectionContent(value);
        if (!Array.isArray(content)) throw new Error("Invalid brand list");
        return Object.freeze(content.map(adaptManagedBrandSummary));
      },
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;

  const brands = await Promise.all(
    summaries.map(
      async (summary) =>
        (
          await apiRequest({
            operationKey: "brands.get",
            path: generatedOperationPath("getBrand", {
              path: { id: summary.id },
            }),
            locale,
            parseData: adaptManagedBrand,
            retryMode: "safe-read",
            ...(signal === undefined ? {} : { signal }),
          })
        ).data,
    ),
  );
  return Object.freeze(brands);
}

async function writeManagedBrand(
  locale: ApiLocale,
  operationKey: string,
  path: `/${string}`,
  method: "POST" | "PATCH",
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
      parseData: adaptManagedBrand,
      retryMode: "none",
    })
  ).data;
}

export function createManagedBrand(
  locale: ApiLocale,
  request: BrandWriteRequest,
) {
  return writeManagedBrand(
    locale,
    "brands.create",
    generatedOperationPath("createBrand"),
    "POST",
    {
      ikalCompanyId: request.ikalCompanyId,
      legalEntityId: request.legalEntityId,
      nameEn: request.nameEn,
      nameAr: request.nameAr,
      brandCode: request.brandCode,
      brandType: request.brandType,
      positioning: request.positioning,
      descriptionEn: request.descriptionEn,
      descriptionAr: request.descriptionAr,
    },
  );
}

export function updateManagedBrand(
  locale: ApiLocale,
  id: string,
  request: BrandWriteRequest,
) {
  return writeManagedBrand(
    locale,
    "brands.update",
    generatedOperationPath("updateBrand", { path: { id } }),
    "PATCH",
    {
      legalEntityId: request.legalEntityId,
      clearLegalEntity: request.clearLegalEntity ?? false,
      nameEn: request.nameEn,
      nameAr: request.nameAr,
      brandType: request.brandType,
      positioning: request.positioning,
      descriptionEn: request.descriptionEn,
      descriptionAr: request.descriptionAr,
      status: request.status,
      statusReason: request.statusReason,
    },
  );
}

export function activateManagedBrand(locale: ApiLocale, id: string) {
  return writeManagedBrand(
    locale,
    "brands.activate",
    generatedOperationPath("activateBrand", { path: { id } }),
    "POST",
  );
}

export async function loadBrandContact(
  locale: ApiLocale,
  brandId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "brands.contact.read",
      path: generatedOperationPath("get", { path: { brandId } }),
      locale,
      parseData: adaptBrandContact,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function saveBrandContact(
  locale: ApiLocale,
  brandId: string,
  draft: BrandContactDraft,
) {
  return (
    await apiRequest({
      operationKey: "brands.contact.upsert",
      path: generatedOperationPath("upsert", { path: { brandId } }),
      locale,
      method: "PUT",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        phone: draft.phone.trim(),
        email: draft.email.trim(),
        googleMapsUrl: draft.googleMapsUrl.trim(),
        instagramUrl: draft.instagramUrl.trim(),
        tiktokUrl: draft.tiktokUrl.trim(),
        snapchatUrl: draft.snapchatUrl.trim(),
        imageUrl: nullableTrim(draft.imageUrl),
        whatsappUrl: nullableTrim(draft.whatsappUrl),
      }),
      parseData: adaptBrandContact,
      retryMode: "none",
    })
  ).data;
}

function nullableTrim(value: string | undefined): string | null {
  const trimmed = value?.trim();
  return trimmed === undefined || trimmed === "" ? null : trimmed;
}

export function deactivateManagedBrand(
  locale: ApiLocale,
  id: string,
  reason: string,
) {
  return writeManagedBrand(
    locale,
    "brands.deactivate",
    generatedOperationPath("deactivateBrand", { path: { id } }),
    "POST",
    { reason },
  );
}

export interface BrandDestinationWriteRequest {
  readonly destinationType:
    "WEBSITE" | "APP_DEEP_LINK" | "PUBLIC_SPA" | "SOCIAL" | "OTHER";
  readonly url: string;
  readonly labelEn: string;
  readonly labelAr: string;
  readonly sortOrder: number;
  readonly status: "ACTIVE" | "INACTIVE";
  readonly version?: number;
}

export async function loadBrandDestinations(
  locale: ApiLocale,
  brandId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "brands.destinations.list",
      path: generatedOperationPath("listDestinations", {
        path: { id: brandId },
      }),
      locale,
      parseData: (value) => {
        const content = collectionContent(value);
        if (!Array.isArray(content))
          throw new TypeError("Invalid destination list");
        return Object.freeze(content.map(adaptBrandDestination));
      },
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export function createBrandDestination(
  locale: ApiLocale,
  brandId: string,
  request: BrandDestinationWriteRequest,
) {
  return writeBrandDestination(
    locale,
    "brands.destinations.create",
    generatedOperationPath("createDestination", { path: { id: brandId } }),
    "POST",
    request,
  );
}

export function updateBrandDestination(
  locale: ApiLocale,
  brandId: string,
  destinationId: string,
  request: BrandDestinationWriteRequest,
) {
  return writeBrandDestination(
    locale,
    "brands.destinations.update",
    generatedOperationPath("updateDestination", {
      path: { id: brandId, destinationId },
    }),
    "PATCH",
    request,
  );
}

export function deleteBrandDestination(
  locale: ApiLocale,
  brandId: string,
  destinationId: string,
) {
  return apiRequest({
    operationKey: "brands.destinations.delete",
    path: generatedOperationPath("deleteDestination", {
      path: { id: brandId, destinationId },
    }),
    locale,
    method: "DELETE",
    parseData: () => undefined,
    retryMode: "none",
  });
}

async function writeBrandDestination(
  locale: ApiLocale,
  operationKey: string,
  path: `/${string}`,
  method: "POST" | "PATCH",
  request: BrandDestinationWriteRequest,
) {
  return (
    await apiRequest({
      operationKey,
      path,
      locale,
      method,
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(request),
      parseData: adaptBrandDestination,
      retryMode: "none",
    })
  ).data;
}
