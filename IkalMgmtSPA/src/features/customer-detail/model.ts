import type { CurrentScope } from "@shared/scope/current-scope";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  parseUtcInstant,
  type UtcInstant,
} from "@shared/api/adapters/date-time";
import type {
  LoyaltyAccount,
  WalletAccount,
} from "@features/loyalty-settings/model";

export const customerDetailContract = Object.freeze({
  summarySearchAvailable: true,
  addressesAvailable: true,
  completeProfileAvailable: true,
  orderHistoryAvailable: true,
  complaintHistoryAvailable: true,
  ratingHistoryAvailable: true,
  loyaltyAvailable: true,
  walletAvailable: true,
  privacyRequestsAvailable: true,
  statusMutationAvailable: false,
});

export const customerDetailPermissions = Object.freeze({
  read: Permission.CustomerRead,
  sensitiveRead: Permission.CustomerSensitiveRead,
  privacyManage: Permission.CustomerPrivacyManage,
  statusAction: null,
});

export const customerDetailPrivacyPolicy = Object.freeze({
  opaqueRouteIdRequired: true,
  routeIdMayBeDisplayed: false,
  persistentCacheAllowed: false,
  payloadsAllowedInLogsOrAnalytics: false,
  clearOnLogoutOrScopeChange: true,
  successProjectionAvailable: true,
  sensitiveReadIsAudited: true,
});

export type CustomerDetailSection =
  | "profile"
  | "addresses"
  | "orders"
  | "complaints"
  | "ratings"
  | "loyalty"
  | "wallet"
  | "privacy";

export const customerDetailSections: readonly CustomerDetailSection[] =
  Object.freeze([
    "profile",
    "addresses",
    "orders",
    "complaints",
    "ratings",
    "loyalty",
    "wallet",
    "privacy",
  ]);

export const customerDetailSectionPermissions = Object.freeze({
  profile: Object.freeze([Permission.CustomerRead]),
  addresses: Object.freeze([Permission.CustomerRead]),
  orders: Object.freeze([Permission.CustomerRead, Permission.OrdersOrderRead]),
  complaints: Object.freeze([
    Permission.ComplaintRead,
    Permission.CustomerRead,
  ]),
  ratings: Object.freeze([Permission.RatingModerate, Permission.CustomerRead]),
  loyalty: Object.freeze([
    Permission.LoyaltyRead,
    Permission.LoyaltyAccountRead,
    Permission.LoyaltyManage,
  ]),
  wallet: Object.freeze([
    Permission.LoyaltyRead,
    Permission.LoyaltyAccountRead,
    Permission.WalletAdjust,
  ]),
  privacy: Object.freeze([Permission.CustomerPrivacyManage]),
} satisfies Readonly<Record<CustomerDetailSection, readonly string[]>>);

export const privacyRequestOutcomes = Object.freeze([
  "COMPLETED",
  "REJECTED",
] as const);
export type PrivacyRequestOutcome = (typeof privacyRequestOutcomes)[number];

export interface CustomerDetailViewModel {
  readonly id: string;
  readonly fullName: string;
  readonly phone: string;
  readonly email: string | null;
  readonly status: string;
  readonly createdAt: UtcInstant;
}

export interface CustomerAddressViewModel {
  readonly id: string;
  readonly label: string;
  readonly city: string;
  readonly district: string;
  readonly cityId: string | null;
  readonly neighborhoodId: string | null;
  readonly canonicalCityNameAr: string | null;
  readonly canonicalCityNameEn: string | null;
  readonly canonicalNeighborhoodNameAr: string | null;
  readonly canonicalNeighborhoodNameEn: string | null;
  readonly locationResolutionStatus: "RESOLVED" | "UNRESOLVED" | "AMBIGUOUS";
  readonly addressLine: string;
  readonly latitude: string | null;
  readonly longitude: string | null;
  readonly defaultAddress: boolean;
}

export interface PrivacyRequestViewModel {
  readonly id: string;
  readonly customerId: string;
  readonly requestType: string;
  readonly status: string;
  readonly outcome: string | null;
  readonly notes: string | null;
  readonly resolutionNotes: string | null;
  readonly submittedAt: UtcInstant;
  readonly resolvedAt: UtcInstant | null;
  readonly version: number;
}

export function adaptCustomerDetail(value: unknown): CustomerDetailViewModel {
  if (typeof value !== "object" || value === null) {
    throw new TypeError("Customer detail must be an object");
  }
  const record = value as Record<string, unknown>;
  const email = record["email"];
  if (email !== null && email !== undefined && typeof email !== "string") {
    throw new TypeError("Customer field email must be a string or null");
  }
  return Object.freeze({
    id: requiredString(record, "id"),
    fullName: requiredString(record, "fullName"),
    phone: requiredString(record, "phone"),
    email: email ?? null,
    status: requiredString(record, "status"),
    createdAt: parseUtcInstant(record["createdAt"]),
  });
}

export function adaptCustomerAddresses(
  value: unknown,
): readonly CustomerAddressViewModel[] {
  if (!Array.isArray(value)) {
    throw new TypeError("Customer addresses must be an array");
  }
  return Object.freeze(
    value.map((item) => {
      if (typeof item !== "object" || item === null) {
        throw new TypeError("Customer address must be an object");
      }
      const record = item as Record<string, unknown>;
      return Object.freeze({
        id: requiredString(record, "id"),
        label: requiredString(record, "label"),
        city: requiredString(record, "city"),
        district: requiredString(record, "district"),
        cityId: optionalString(record["cityId"]),
        neighborhoodId: optionalString(record["neighborhoodId"]),
        canonicalCityNameAr: optionalString(record["canonicalCityNameAr"]),
        canonicalCityNameEn: optionalString(record["canonicalCityNameEn"]),
        canonicalNeighborhoodNameAr: optionalString(
          record["canonicalNeighborhoodNameAr"],
        ),
        canonicalNeighborhoodNameEn: optionalString(
          record["canonicalNeighborhoodNameEn"],
        ),
        locationResolutionStatus: requiredString(
          record,
          "locationResolutionStatus",
        ) as CustomerAddressViewModel["locationResolutionStatus"],
        addressLine: requiredString(record, "addressLine"),
        latitude: optionalDecimal(record["latitude"], "latitude"),
        longitude: optionalDecimal(record["longitude"], "longitude"),
        defaultAddress: requiredBoolean(record, "defaultAddress"),
      });
    }),
  );
}

export interface ServiceabilityAssessment {
  readonly deliverable: boolean;
  readonly reasonCode: string;
  readonly resolutionStatus: string;
  readonly cityId: string | null;
  readonly neighborhoodId: string | null;
  readonly latitude: string | null;
  readonly longitude: string | null;
  readonly canonicalPairActive: boolean;
  readonly matchedServiceAreaId: string | null;
  readonly matchedServiceAreaNameEn: string | null;
  readonly matchedServiceAreaNameAr: string | null;
  readonly matchedAreaType: string | null;
  readonly cityMatched: boolean;
  readonly neighborhoodMatched: boolean;
  readonly geometryMatched: boolean;
  readonly radiusKm: string | null;
  readonly centerLatitude: string | null;
  readonly centerLongitude: string | null;
  readonly polygonConfigured: boolean;
}

export function adaptServiceabilityAssessment(
  value: unknown,
): ServiceabilityAssessment {
  if (typeof value !== "object" || value === null)
    throw new TypeError("Serviceability assessment must be an object");
  const x = value as Record<string, unknown>;
  return Object.freeze({
    deliverable: requiredBoolean(x, "deliverable"),
    reasonCode: requiredString(x, "reasonCode"),
    resolutionStatus: requiredString(x, "resolutionStatus"),
    cityId: optionalString(x["cityId"]),
    neighborhoodId: optionalString(x["neighborhoodId"]),
    latitude: optionalDecimal(x["latitude"], "latitude"),
    longitude: optionalDecimal(x["longitude"], "longitude"),
    canonicalPairActive: requiredBoolean(x, "canonicalPairActive"),
    matchedServiceAreaId: optionalString(x["matchedServiceAreaId"]),
    matchedServiceAreaNameEn: optionalString(x["matchedServiceAreaNameEn"]),
    matchedServiceAreaNameAr: optionalString(x["matchedServiceAreaNameAr"]),
    matchedAreaType: optionalString(x["matchedAreaType"]),
    cityMatched: requiredBoolean(x, "cityMatched"),
    neighborhoodMatched: requiredBoolean(x, "neighborhoodMatched"),
    geometryMatched: requiredBoolean(x, "geometryMatched"),
    radiusKm: optionalDecimal(x["radiusKm"], "radiusKm"),
    centerLatitude: optionalDecimal(x["centerLatitude"], "centerLatitude"),
    centerLongitude: optionalDecimal(x["centerLongitude"], "centerLongitude"),
    polygonConfigured: requiredBoolean(x, "polygonConfigured"),
  });
}

export function adaptPrivacyRequest(value: unknown): PrivacyRequestViewModel {
  if (typeof value !== "object" || value === null) {
    throw new TypeError("Privacy request must be an object");
  }
  const record = value as Record<string, unknown>;
  return Object.freeze({
    id: requiredString(record, "id"),
    customerId: requiredString(record, "customerId"),
    requestType: requiredString(record, "requestType"),
    status: requiredString(record, "status"),
    outcome: optionalString(record["outcome"]),
    notes: optionalString(record["notes"]),
    resolutionNotes: optionalString(record["resolutionNotes"]),
    submittedAt: parseUtcInstant(record["submittedAt"]),
    resolvedAt:
      record["resolvedAt"] === null || record["resolvedAt"] === undefined
        ? null
        : parseUtcInstant(record["resolvedAt"]),
    version: requiredNonNegativeInteger(record, "version"),
  });
}

export function adaptPrivacyRequests(
  value: unknown,
): readonly PrivacyRequestViewModel[] {
  if (!Array.isArray(value)) {
    throw new TypeError("Privacy requests must be an array");
  }
  return Object.freeze(value.map(adaptPrivacyRequest));
}

export function mayLoadCustomerDetailSection(input: {
  readonly section: CustomerDetailSection;
  readonly selectedSection: CustomerDetailSection;
  readonly effectivePermissions: ReadonlySet<string>;
}): boolean {
  return (
    input.section === input.selectedSection &&
    customerDetailSectionPermissions[input.section].some((permission) =>
      input.effectivePermissions.has(permission),
    )
  );
}

export function firstPermittedCustomerDetailSection(
  effectivePermissions: ReadonlySet<string>,
): CustomerDetailSection {
  return (
    customerDetailSections.find((section) =>
      customerDetailSectionPermissions[section].some((permission) =>
        effectivePermissions.has(permission),
      ),
    ) ?? "profile"
  );
}

export function maySubmitCustomerLifecycleAction(input: {
  readonly actionPermission: string | null;
  readonly effectivePermissions: ReadonlySet<string>;
  readonly confirmed: boolean;
  readonly reason: string;
  readonly auditAcknowledged: boolean;
}): boolean {
  return (
    input.actionPermission !== null &&
    input.effectivePermissions.has(input.actionPermission) &&
    input.confirmed &&
    input.reason.trim().length > 0 &&
    input.auditAcknowledged
  );
}

export function mayResolvePrivacyRequest(input: {
  readonly effectivePermissions: ReadonlySet<string>;
  readonly outcome: string;
  readonly confirmed: boolean;
  readonly reason: string;
  readonly auditAcknowledged: boolean;
  readonly open: boolean;
}): boolean {
  return (
    input.open &&
    input.effectivePermissions.has(customerDetailPermissions.privacyManage) &&
    (privacyRequestOutcomes as readonly string[]).includes(input.outcome) &&
    input.confirmed &&
    input.reason.trim().length >= 3 &&
    input.auditAcknowledged
  );
}

export function isOpenPrivacyRequest(status: string): boolean {
  return status === "SUBMITTED" || status === "IN_REVIEW";
}

export function customerDetailResourceState(
  status: number,
): "not-found" | "error" {
  return status === 403 || status === 404 ? "not-found" : "error";
}

export function customerDetailAccess(
  effectivePermissions: ReadonlySet<string>,
) {
  return Object.freeze({
    mayLoadBase: effectivePermissions.has(customerDetailPermissions.read),
    mayLoadSensitive: effectivePermissions.has(
      customerDetailPermissions.sensitiveRead,
    ),
    mayAdjustLoyalty:
      effectivePermissions.has(Permission.LoyaltyManage) ||
      effectivePermissions.has(Permission.LoyaltyPointsAdjust),
    mayAdjustWallet: effectivePermissions.has(Permission.WalletAdjust),
    mayManagePrivacy: effectivePermissions.has(
      customerDetailPermissions.privacyManage,
    ),
    mayChangeStatus: false,
  });
}

export function customerDetailQueryKey(
  scope: CurrentScope,
  customerId: string,
) {
  return [
    "customers",
    "detail",
    customerId,
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
  ] as const;
}

export function customerDetailSectionQueryKey(
  scope: CurrentScope,
  customerId: string,
  section: CustomerDetailSection,
) {
  return [...customerDetailQueryKey(scope, customerId), section] as const;
}

export function customerAddressesQueryKey(
  scope: CurrentScope,
  customerId: string,
) {
  return customerDetailSectionQueryKey(scope, customerId, "addresses");
}

export function relatedCustomerResourceHref(
  section: "orders" | "complaints",
  resourceId: string,
): string {
  return section === "orders" ? `/orders/${resourceId}` : "/complaints";
}

export type CustomerDetailStateKind =
  | "loading"
  | "empty"
  | "filtered-empty"
  | "permission-limited"
  | "validation"
  | "conflict"
  | "rate-limited"
  | "not-found"
  | "integration-error"
  | "offline"
  | "disabled"
  | "submitting";

export type CustomerDetailState =
  | { readonly kind: CustomerDetailStateKind }
  | {
      readonly kind: "success";
      readonly customer: CustomerDetailViewModel;
      readonly selectedSection: CustomerDetailSection;
      readonly addresses: readonly CustomerAddressViewModel[] | null;
      readonly addressesState:
        | "idle"
        | "loading"
        | "success"
        | "validation"
        | "conflict"
        | "rate-limited"
        | "not-found"
        | "integration-error"
        | "offline"
        | "permission-limited";
      readonly records: readonly Record<string, unknown>[];
      readonly recordsLoading: boolean;
      readonly loyalty: LoyaltyAccount | null;
      readonly wallet: WalletAccount | null;
      readonly privacyRequests: readonly PrivacyRequestViewModel[];
      readonly selectedPrivacyRequest: PrivacyRequestViewModel | null;
      readonly sectionLoading: boolean;
    };

function requiredString(record: Record<string, unknown>, key: string): string {
  const value = record[key];
  if (typeof value !== "string" || value.length === 0) {
    throw new TypeError(`Customer field ${key} must be a non-empty string`);
  }
  return value;
}

function requiredBoolean(
  record: Record<string, unknown>,
  key: string,
): boolean {
  const value = record[key];
  if (typeof value !== "boolean") {
    throw new TypeError(`Customer field ${key} must be a boolean`);
  }
  return value;
}

function requiredNonNegativeInteger(
  record: Record<string, unknown>,
  key: string,
): number {
  const value = record[key];
  if (typeof value !== "number" || !Number.isInteger(value) || value < 0) {
    throw new TypeError(`Customer field ${key} must be a non-negative integer`);
  }
  return value;
}

function optionalString(value: unknown): string | null {
  if (value === null || value === undefined) return null;
  if (typeof value !== "string") {
    throw new TypeError("Optional string field is invalid");
  }
  return value;
}

function optionalDecimal(value: unknown, field: string): string | null {
  if (value === null || value === undefined) return null;
  if (typeof value === "number" && Number.isFinite(value)) {
    return String(value);
  }
  if (typeof value === "string" && value.trim() !== "") {
    return value;
  }
  throw new TypeError(`Customer field ${field} must be a decimal or null`);
}
