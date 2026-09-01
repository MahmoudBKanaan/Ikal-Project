import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import { Permission } from "@shared/permissions/permission-catalogue";

export const legalEntitiesManagementPermissions = Object.freeze({
  read: Permission.LegalEntityRead,
  manage: Permission.LegalEntityManage,
});

export interface RelatedOrganization {
  readonly id: string;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly status: string;
  readonly code: string | null;
}

export interface ManagedLegalEntity {
  readonly id: string;
  readonly companyId: string;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly commercialRegistrationNumber: string | null;
  readonly vatRegistrationNumber: string | null;
  readonly nationalAddress: string | null;
  readonly city: string | null;
  readonly cityId: string | null;
  readonly neighborhoodId: string | null;
  readonly countryCode: string;
  readonly street: string | null;
  readonly buildingNumber: string | null;
  readonly district: string | null;
  readonly postalCode: string | null;
  readonly vatReady: boolean;
  readonly status: "ACTIVE" | "SUSPENDED";
  readonly version: number;
  readonly relatedBrands: readonly RelatedOrganization[];
  readonly relatedOutlets: readonly RelatedOrganization[];
}

export type LegalEntitiesManagementState =
  | { readonly kind: "loading" }
  | { readonly kind: "empty" }
  | { readonly kind: "filtered-empty" }
  | { readonly kind: "permission-limited" }
  | { readonly kind: "validation" }
  | { readonly kind: "conflict" }
  | { readonly kind: "rate-limited" }
  | { readonly kind: "integration-error" }
  | { readonly kind: "offline" }
  | { readonly kind: "disabled" }
  | { readonly kind: "submitting" }
  | { readonly kind: "not-found" }
  | {
      readonly kind: "success";
      readonly entities: readonly ManagedLegalEntity[];
    };

export function legalEntitiesQueryKey(scope: CurrentScope) {
  return Object.freeze([
    "legal-entities",
    "management",
    ...extendedScopeQueryDimensions(scope),
  ]);
}

function record(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function uuid(value: unknown, field: string): string {
  if (typeof value !== "string" || value.length === 0) {
    throw new TypeError(`${field} must be a UUID`);
  }
  return value;
}

function related(value: unknown): RelatedOrganization {
  if (!record(value)) throw new TypeError("Related organization is invalid");
  return Object.freeze({
    id: uuid(value["id"], "id"),
    nameEn: toText(value["nameEn"]),
    nameAr: toText(value["nameAr"]),
    status: toText(value["status"]),
    code: typeof value["code"] === "string" ? value["code"] : null,
  });
}

export function adaptManagedLegalEntity(value: unknown): ManagedLegalEntity {
  if (!record(value)) throw new TypeError("Invalid legal entity");
  return Object.freeze({
    id: uuid(value["id"], "id"),
    companyId: uuid(value["ikalCompanyId"], "ikalCompanyId"),
    nameEn: toText(value["legalNameEn"]),
    nameAr: toText(value["legalNameAr"]),
    commercialRegistrationNumber:
      typeof value["commercialRegistrationNumber"] === "string"
        ? value["commercialRegistrationNumber"]
        : null,
    vatRegistrationNumber:
      typeof value["vatRegistrationNumber"] === "string"
        ? value["vatRegistrationNumber"]
        : null,
    nationalAddress:
      typeof value["nationalAddress"] === "string"
        ? value["nationalAddress"]
        : null,
    city: typeof value["city"] === "string" ? value["city"] : null,
    cityId: typeof value["cityId"] === "string" ? value["cityId"] : null,
    neighborhoodId:
      typeof value["neighborhoodId"] === "string"
        ? value["neighborhoodId"]
        : null,
    countryCode: toText(value["countryCode"], "SA"),
    street: typeof value["street"] === "string" ? value["street"] : null,
    buildingNumber:
      typeof value["buildingNumber"] === "string"
        ? value["buildingNumber"]
        : null,
    district: typeof value["district"] === "string" ? value["district"] : null,
    postalCode:
      typeof value["postalCode"] === "string" ? value["postalCode"] : null,
    vatReady: Boolean(value["vatRegistrationNumber"] && value["street"]),
    status: value["status"] === "SUSPENDED" ? "SUSPENDED" : "ACTIVE",
    version: typeof value["version"] === "number" ? value["version"] : 0,
    relatedBrands: Array.isArray(value["relatedBrands"])
      ? value["relatedBrands"].map(related)
      : [],
    relatedOutlets: Array.isArray(value["relatedOutlets"])
      ? value["relatedOutlets"].map(related)
      : [],
  });
}
import { toText } from "@shared/api/adapters/value-coercion";
