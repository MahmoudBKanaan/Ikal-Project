import { parseDateOnly, type DateOnly } from "@shared/api/adapters/date-time";
import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";

export const employeeReadPermission = "hr.employee.read";
const employeeStatuses = [
  "ACTIVE",
  "ON_LEAVE",
  "SUSPENDED",
  "TERMINATED",
] as const;
export type EmployeeStatus = (typeof employeeStatuses)[number];

export function employeeListAccess(permissions: ReadonlySet<string>) {
  return Object.freeze({ mayLoad: permissions.has(employeeReadPermission) });
}

export interface EmployeeListItem {
  readonly id: string;
  readonly legalEntityId: string;
  readonly brandId: string | null;
  readonly employeeNumber: string;
  readonly fullNameEn: string;
  readonly fullNameAr: string;
  readonly hireDate: DateOnly;
  readonly status: EmployeeStatus;
}

export function adaptEmployeeListItem(value: unknown): EmployeeListItem {
  if (!record(value)) throw new Error("Invalid employee summary");
  return Object.freeze({
    id: uuid(value["id"], "id"),
    legalEntityId: uuid(value["legalEntityId"], "legalEntityId"),
    brandId:
      value["brandId"] === null ? null : uuid(value["brandId"], "brandId"),
    employeeNumber: text(value["employeeNumber"], "employeeNumber"),
    fullNameEn: text(value["fullNameEn"], "fullNameEn"),
    fullNameAr: text(value["fullNameAr"], "fullNameAr"),
    hireDate: parseDateOnly(value["hireDate"]),
    status: enumValue(value["status"], employeeStatuses, "status"),
  });
}

export interface EmployeeListFilters {
  readonly legalEntityId: string | null;
  readonly brandId: string | null;
  readonly status: EmployeeStatus | null;
  readonly query: string | null;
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
    brandId: filters.brandId === null ? null : uuid(filters.brandId, "brandId"),
    status:
      filters.status === null
        ? null
        : enumValue(filters.status, employeeStatuses, "status"),
    query,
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
    filters.brandId,
    filters.status,
    filters.query,
  ] as const;
}

export const employeeListContract = Object.freeze({
  endpoint: "GET /api/v1/hr/employees",
  serverLegalEntityFilter: true,
  serverBrandFilter: true,
  serverStatusFilter: true,
  serverNormalizedTextSearch: true,
  textSearchTransport: "GET-query-parameter",
  sensitiveTextSearchUrlSafe: false,
  serverPagination: false,
  outletProjection: false,
  documentExpiryIndicators: false,
  contactPiiReturned: false,
  authorizationScope: "ikal-company",
});

export const employeeListProjection = Object.freeze({
  included: [
    "id",
    "legalEntityId",
    "brandId",
    "employeeNumber",
    "fullNameEn",
    "fullNameAr",
    "hireDate",
    "status",
  ],
  restrictedOrExcluded: [
    "phone",
    "email",
    "nationalId",
    "salary",
    "bankAccount",
    "documents",
    "documentExpiry",
    "address",
    "emergencyContact",
  ],
} as const);

export const employeeListPaginationPolicy = Object.freeze({
  backendIsPaginated: false,
  clientPaginationMayClaimAuthority: false,
  backendTicket: "IFM-BE-028",
  activationRequiresBoundedResults: true,
});

export const employeeListPrivacyPolicy = Object.freeze({
  persistentCacheAllowed: false,
  sensitiveDetailPrefetchAllowed: false,
  payloadsAllowedInUrlsLogsAnalyticsOrScreenshots: false,
  clearOnLogoutPermissionOrScopeChange: true,
  clearOnTerminalSessionFailure: true,
  browserStorageAllowed: false,
  employeeSearchTextAllowedInUrl: false,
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
      readonly employees: readonly EmployeeListItem[];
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
