import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { collectionContent } from "@shared/api/adapters/collection";
import { adaptManagedLegalEntity, type ManagedLegalEntity } from "./model";

export interface LegalEntityWriteRequest {
  readonly ikalCompanyId?: string;
  readonly legalNameEn: string;
  readonly legalNameAr: string;
  readonly commercialRegistrationNumber?: string | null;
  readonly vatRegistrationNumber?: string | null;
  readonly nationalAddress?: string | null;
  readonly city?: string | null;
  readonly cityId?: string | null;
  readonly neighborhoodId?: string | null;
  readonly countryCode: string;
  readonly street?: string | null;
  readonly buildingNumber?: string | null;
  readonly additionalNumber?: string | null;
  readonly district?: string | null;
  readonly province?: string | null;
  readonly postalCode?: string | null;
}

async function write(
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
      parseData: adaptManagedLegalEntity,
      retryMode: "none",
    })
  ).data;
}

export async function loadManagedLegalEntities(
  locale: ApiLocale,
  companyId: string,
  signal?: AbortSignal,
): Promise<readonly ManagedLegalEntity[]> {
  return (
    await apiRequest({
      operationKey: "legal-entities.search",
      path: generatedOperationPath("searchLegalEntities", {
        query: { ikalCompanyId: companyId },
      }),
      locale,
      parseData: (value) => {
        const content = collectionContent(value);
        if (!Array.isArray(content))
          throw new TypeError("Invalid legal entity list");
        return Object.freeze(content.map(adaptManagedLegalEntity));
      },
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadManagedLegalEntity(
  locale: ApiLocale,
  id: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "legal-entities.detail",
      path: generatedOperationPath("getLegalEntity", { path: { id } }),
      locale,
      parseData: adaptManagedLegalEntity,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export function createManagedLegalEntity(
  locale: ApiLocale,
  request: LegalEntityWriteRequest,
) {
  return write(
    locale,
    "legal-entities.create",
    generatedOperationPath("createLegalEntity"),
    "POST",
    request,
  );
}

export function updateManagedLegalEntity(
  locale: ApiLocale,
  id: string,
  request: LegalEntityWriteRequest,
) {
  return write(
    locale,
    "legal-entities.update",
    generatedOperationPath("updateLegalEntity", { path: { id } }),
    "PATCH",
    request,
  );
}

export function activateManagedLegalEntity(locale: ApiLocale, id: string) {
  return write(
    locale,
    "legal-entities.activate",
    generatedOperationPath("activateLegalEntity", { path: { id } }),
    "POST",
  );
}

export function deactivateManagedLegalEntity(
  locale: ApiLocale,
  id: string,
  reason: string,
) {
  return write(
    locale,
    "legal-entities.deactivate",
    generatedOperationPath("deactivateLegalEntity", { path: { id } }),
    "POST",
    { reason },
  );
}
