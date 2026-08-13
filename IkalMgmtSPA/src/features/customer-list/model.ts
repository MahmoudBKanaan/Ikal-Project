import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import {
  parseUtcInstant,
  type UtcInstant,
} from "@shared/api/adapters/date-time";

export const customerListPermissions = Object.freeze({
  read: "customer.read",
  export: "crm.customer.export",
});

export const customerListPrivacyPolicy = Object.freeze({
  persistentCacheAllowed: false,
  contactValuesAllowedInUrl: false,
  customerPayloadsAllowedInLogsOrAnalytics: false,
  clearOnLogoutOrScopeChange: true,
});

export const customerDirectoryPolicy = Object.freeze({
  serverPaginationRequired: true,
  loadAllCustomersAllowed: false,
  detailFieldsAllowedInRows: false,
  clientCalculatedOrderMetricsAllowed: false,
  clientCalculatedComplaintFlagAllowed: false,
});

export const customerExportPolicy = Object.freeze({
  permission: customerListPermissions.export,
  confirmationRequired: true,
  progressRequired: true,
  serverFilenameRequired: true,
  auditNoticeRequired: true,
  objectUrlMustBeRevoked: true,
  persistentDownloadUrlAllowed: false,
});

export interface CustomerListItemViewModel {
  readonly id: string;
  readonly fullName: string;
  readonly maskedPhone: string;
  readonly email: string | null;
  readonly status: string;
  readonly createdAt: UtcInstant;
}

export interface CustomerListPageViewModel {
  readonly customers: readonly CustomerListItemViewModel[];
  readonly page: number;
  readonly size: number;
  readonly totalElements: number;
  readonly totalPages: number;
}

function requiredString(record: Record<string, unknown>, key: string): string {
  const value = record[key];
  if (typeof value !== "string" || value.length === 0) {
    throw new TypeError(`Customer field ${key} must be a non-empty string`);
  }
  return value;
}

export function adaptCustomerListPage(
  data: unknown,
): CustomerListPageViewModel {
  if (typeof data !== "object" || data === null) {
    throw new TypeError("Customer page must be an object");
  }
  const page = data as Record<string, unknown>;
  if (!Array.isArray(page["content"])) {
    throw new TypeError("Customer page content must be an array");
  }
  const numberField = (key: string): number => {
    const value = page[key];
    if (
      typeof value !== "number" ||
      !Number.isSafeInteger(value) ||
      value < 0
    ) {
      throw new TypeError(
        `Customer page ${key} must be a non-negative integer`,
      );
    }
    return value;
  };
  return Object.freeze({
    customers: Object.freeze(
      page["content"].map((item) => {
        if (typeof item !== "object" || item === null) {
          throw new TypeError("Customer summary must be an object");
        }
        const record = item as Record<string, unknown>;
        const email = record["email"];
        if (
          email !== null &&
          email !== undefined &&
          typeof email !== "string"
        ) {
          throw new TypeError("Customer field email must be a string or null");
        }
        return Object.freeze({
          id: requiredString(record, "id"),
          fullName: requiredString(record, "fullName"),
          maskedPhone: requiredString(record, "phone"),
          email: email ?? null,
          status: requiredString(record, "status"),
          createdAt: parseUtcInstant(record["createdAt"]),
        });
      }),
    ),
    page: numberField("page"),
    size: numberField("size"),
    totalElements: numberField("totalElements"),
    totalPages: numberField("totalPages"),
  });
}

export function customerListAccess(effectivePermissions: ReadonlySet<string>) {
  return Object.freeze({
    mayLoad: effectivePermissions.has(customerListPermissions.read),
    mayExport: effectivePermissions.has(customerListPermissions.export),
  });
}

export function mayStartCustomerExport(input: {
  readonly effectivePermissions: ReadonlySet<string>;
  readonly exportPolicyApproved: boolean;
  readonly confirmed: boolean;
}): boolean {
  return (
    input.effectivePermissions.has(customerListPermissions.export) &&
    input.exportPolicyApproved &&
    input.confirmed
  );
}

export function mayLinkCustomerDetail(input: {
  readonly effectivePermissions: ReadonlySet<string>;
  readonly detailRouteAvailable: boolean;
}): boolean {
  return (
    input.detailRouteAvailable &&
    input.effectivePermissions.has(customerListPermissions.read)
  );
}

export function customerListQueryKey(
  scope: CurrentScope,
  filters: {
    readonly query: string;
    readonly status: string | null;
    readonly page: number;
    readonly size: number;
  },
) {
  return [
    "customers",
    "list",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
    filters.query,
    filters.status,
    filters.page,
    filters.size,
  ] as const;
}

export type CustomerListState =
  | {
      readonly kind:
        | "loading"
        | "empty"
        | "filtered-empty"
        | "permission-limited"
        | "validation"
        | "conflict"
        | "rate-limited"
        | "integration-error"
        | "offline"
        | "disabled"
        | "submitting";
    }
  | {
      readonly kind: "success";
      readonly page: CustomerListPageViewModel;
      readonly canExport: boolean;
    };
