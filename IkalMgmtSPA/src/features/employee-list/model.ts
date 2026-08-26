import { parseDateOnly, type DateOnly } from "@shared/api/adapters/date-time";
import { generatedOperationDescriptor } from "@shared/api/adapters/generated-operations";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";

export const employeeReadPermission = Permission.HrEmployeeRead;
const employeeStatuses = [
  "ACTIVE",
  "ON_LEAVE",
  "SUSPENDED",
  "TERMINATED",
] as const;
export type EmployeeStatus = (typeof employeeStatuses)[number];
const documentExpiryIndicators = [
  "NONE",
  "CURRENT",
  "EXPIRING_SOON",
  "EXPIRED",
] as const;
export type DocumentExpiryIndicator = (typeof documentExpiryIndicators)[number];

export function employeeListAccess(permissions: ReadonlySet<string>) {
  return Object.freeze({ mayLoad: permissions.has(employeeReadPermission) });
}

export interface EmployeeListItem {
  readonly id: string;
  readonly legalEntityId: string;
  readonly departmentId: string | null;
  readonly brandId: string | null;
  readonly outletId: string | null;
  readonly employeeNumber: string;
  readonly fullNameEn: string;
  readonly fullNameAr: string;
  readonly hireDate: DateOnly;
  readonly status: EmployeeStatus;
  readonly documentExpiryIndicator: DocumentExpiryIndicator;
  readonly nearestDocumentExpiryDate: DateOnly | null;
}

export function adaptEmployeeListItem(value: unknown): EmployeeListItem {
  if (!record(value)) throw new Error("Invalid employee summary");
  return Object.freeze({
    id: uuid(value["id"], "id"),
    legalEntityId: uuid(value["legalEntityId"], "legalEntityId"),
    departmentId: optionalUuid(value["departmentId"], "departmentId"),
    brandId:
      value["brandId"] === null ? null : uuid(value["brandId"], "brandId"),
    outletId: optionalUuid(value["outletId"], "outletId"),
    employeeNumber: text(value["employeeNumber"], "employeeNumber"),
    fullNameEn: text(value["fullNameEn"], "fullNameEn"),
    fullNameAr: text(value["fullNameAr"], "fullNameAr"),
    hireDate: parseDateOnly(value["hireDate"]),
    status: enumValue(value["status"], employeeStatuses, "status"),
    documentExpiryIndicator: enumValue(
      value["documentExpiryIndicator"],
      documentExpiryIndicators,
      "documentExpiryIndicator",
    ),
    nearestDocumentExpiryDate:
      value["nearestDocumentExpiryDate"] == null
        ? null
        : parseDateOnly(value["nearestDocumentExpiryDate"]),
  });
}

export interface EmployeeListPage {
  readonly employees: readonly EmployeeListItem[];
  readonly page: number;
  readonly size: number;
  readonly totalElements: number;
  readonly totalPages: number;
  readonly hasNext: boolean;
  readonly hasPrevious: boolean;
}

export function adaptEmployeeListPage(value: unknown): EmployeeListPage {
  if (!record(value) || !Array.isArray(value["content"]))
    throw new Error("Invalid employee page");
  const size = nonNegativeInteger(value["size"], "size");
  if (size < 1 || size > 100) throw new Error("Invalid employee page size");
  return Object.freeze({
    employees: Object.freeze(value["content"].map(adaptEmployeeListItem)),
    page: nonNegativeInteger(value["page"], "page"),
    size,
    totalElements: nonNegativeInteger(value["totalElements"], "totalElements"),
    totalPages: nonNegativeInteger(value["totalPages"], "totalPages"),
    hasNext: booleanValue(value["hasNext"], "hasNext"),
    hasPrevious: booleanValue(value["hasPrevious"], "hasPrevious"),
  });
}

export interface EmployeeListFilters {
  readonly legalEntityId: string | null;
  readonly departmentId: string | null;
  readonly brandId: string | null;
  readonly outletId: string | null;
  readonly status: EmployeeStatus | null;
  readonly documentExpiry: DocumentExpiryIndicator | null;
  readonly query: string | null;
  readonly page: number;
  readonly size: number;
}

export function validateEmployeeListFilters(
  filters: EmployeeListFilters,
): EmployeeListFilters {
  const trimmedQuery = filters.query?.trim();
  const query =
    trimmedQuery === undefined || trimmedQuery === "" ? null : trimmedQuery;
  if (query !== null && query.length > 200) {
    throw new Error("Employee search query is too long");
  }
  return Object.freeze({
    legalEntityId:
      filters.legalEntityId === null
        ? null
        : uuid(filters.legalEntityId, "legalEntityId"),
    departmentId: optionalUuid(filters.departmentId, "departmentId"),
    brandId: filters.brandId === null ? null : uuid(filters.brandId, "brandId"),
    outletId: optionalUuid(filters.outletId, "outletId"),
    status:
      filters.status === null
        ? null
        : enumValue(filters.status, employeeStatuses, "status"),
    documentExpiry:
      filters.documentExpiry === null
        ? null
        : enumValue(
            filters.documentExpiry,
            documentExpiryIndicators,
            "documentExpiry",
          ),
    query,
    page: boundedInteger(filters.page, "page", 0, Number.MAX_SAFE_INTEGER),
    size: boundedInteger(filters.size, "size", 1, 100),
  });
}

export function employeeListQueryKey(
  scope: CurrentScope,
  filters: EmployeeListFilters,
) {
  return [
    "hr",
    "employees",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
    filters.legalEntityId,
    filters.departmentId,
    filters.brandId,
    filters.outletId,
    filters.status,
    filters.documentExpiry,
    filters.query,
    filters.page,
    filters.size,
  ] as const;
}

export const employeeListContract = Object.freeze({
  endpoint: generatedOperationDescriptor("searchEmployees"),
  serverLegalEntityFilter: true,
  serverBrandFilter: true,
  serverStatusFilter: true,
  serverNormalizedTextSearch: true,
  textSearchTransport: "GET-query-parameter",
  sensitiveTextSearchUrlSafe: false,
  serverPagination: true,
  departmentProjection: true,
  outletProjection: true,
  documentExpiryIndicators: true,
  contactPiiReturned: false,
  authorizationScope: "exact-assigned-scope-sets",
});

export const employeeListProjection = Object.freeze({
  included: [
    "id",
    "legalEntityId",
    "departmentId",
    "brandId",
    "outletId",
    "employeeNumber",
    "fullNameEn",
    "fullNameAr",
    "hireDate",
    "status",
    "documentExpiryIndicator",
    "nearestDocumentExpiryDate",
  ],
  restrictedOrExcluded: [
    "phone",
    "email",
    "nationalId",
    "salary",
    "bankAccount",
    "documents",
    "address",
    "emergencyContact",
  ],
} as const);

export const employeeListPaginationPolicy = Object.freeze({
  backendIsPaginated: true,
  clientPaginationMayClaimAuthority: false,
  maximumPageSize: 100,
  defaultPageSize: 20,
});

export const employeeListPrivacyPolicy = Object.freeze({
  persistentCacheAllowed: false,
  sensitiveDetailPrefetchAllowed: false,
  payloadsAllowedInUrlsLogsAnalyticsOrScreenshots: false,
  clearOnLogoutPermissionOrScopeChange: true,
  clearOnTerminalSessionFailure: true,
  browserStorageAllowed: false,
  employeeSearchTextAllowedInBrowserRouteUrl: false,
  employeeSearchTextSentOnlyToCanonicalApiQuery: true,
  realEmployeeDataInFixtures: false,
  screenshotFixturesMustBeSynthetic: true,
});

export const employeeListDisplayPolicy = Object.freeze({
  bilingualNames: true,
  bidiIsolation: true,
  hireDateIsDateOnly: true,
  timeZoneConversionAppliedToHireDate: false,
  currency: "not-applicable",
});

export type EmployeeListState =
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
      readonly page: EmployeeListPage;
    };

function record(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function text(value: unknown, field: string): string {
  if (typeof value !== "string" || value.trim() === "")
    throw new Error(`Invalid ${field}`);
  return value;
}

function uuid(value: unknown, field: string): string {
  const result = text(value, field);
  if (
    !/^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu.test(
      result,
    )
  )
    throw new Error(`Invalid ${field}`);
  return result;
}

function enumValue<T extends string>(
  value: unknown,
  allowed: readonly T[],
  field: string,
): T {
  if (typeof value !== "string" || !allowed.includes(value as T))
    throw new Error(`Invalid ${field}`);
  return value as T;
}

function optionalUuid(value: unknown, field: string): string | null {
  return value == null ? null : uuid(value, field);
}

function nonNegativeInteger(value: unknown, field: string): number {
  return boundedInteger(value, field, 0, Number.MAX_SAFE_INTEGER);
}

function boundedInteger(
  value: unknown,
  field: string,
  minimum: number,
  maximum: number,
): number {
  if (
    typeof value !== "number" ||
    !Number.isSafeInteger(value) ||
    value < minimum ||
    value > maximum
  )
    throw new Error(`Invalid ${field}`);
  return value;
}

function booleanValue(value: unknown, field: string): boolean {
  if (typeof value !== "boolean") throw new Error(`Invalid ${field}`);
  return value;
}
