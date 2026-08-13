import type { ApiLocale } from "@shared/api/contracts/api-response";
import type { HttpTransport } from "@shared/api/client/transport";
import { apiRequest } from "@shared/api/client/request";
import { adaptManagedBrand } from "./model";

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
      "/api/v1/brands",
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
      `/api/v1/brands/${encodeURIComponent(id)}`,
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
      `/api/v1/brands/${encodeURIComponent(id)}/activate`,
      "POST",
      undefined,
      "brands.activate",
    );
  }
  deactivate(id: string, reason: string) {
    return this.write(
      `/api/v1/brands/${encodeURIComponent(id)}/deactivate`,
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
  return (
    await apiRequest({
      operationKey: "brands.search",
      path: `/api/v1/brands?ikalCompanyId=${encodeURIComponent(companyId)}`,
      locale,
      parseData: (value) => {
        const content =
          typeof value === "object" && value !== null && "content" in value
            ? (value as { readonly content: unknown }).content
            : value;
        if (!Array.isArray(content)) throw new Error("Invalid brand list");
        return Object.freeze(content.map(adaptManagedBrand));
      },
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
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
  return writeManagedBrand(locale, "brands.create", "/api/v1/brands", "POST", {
    ikalCompanyId: request.ikalCompanyId,
    legalEntityId: request.legalEntityId,
    nameEn: request.nameEn,
    nameAr: request.nameAr,
    brandCode: request.brandCode,
    brandType: request.brandType,
    positioning: request.positioning,
    descriptionEn: request.descriptionEn,
    descriptionAr: request.descriptionAr,
  });
}

export function updateManagedBrand(
  locale: ApiLocale,
  id: string,
  request: BrandWriteRequest,
) {
  return writeManagedBrand(
    locale,
    "brands.update",
    `/api/v1/brands/${encodeURIComponent(id)}`,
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
    `/api/v1/brands/${encodeURIComponent(id)}/activate`,
    "POST",
  );
}

export function deactivateManagedBrand(
  locale: ApiLocale,
  id: string,
  reason: string,
) {
  return writeManagedBrand(
    locale,
    "brands.deactivate",
    `/api/v1/brands/${encodeURIComponent(id)}/deactivate`,
    "POST",
    { reason },
  );
}
