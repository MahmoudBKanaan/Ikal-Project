import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { loyaltyMutations } from "@features/loyalty-settings/api";
import {
  adaptLoyaltyAccount,
  adaptWalletAccount,
} from "@features/loyalty-settings/model";
import {
  adaptCustomerAddresses,
  adaptCustomerDetail,
  adaptPrivacyRequest,
  adaptPrivacyRequests,
  adaptServiceabilityAssessment,
  type PrivacyRequestOutcome,
} from "./model";
import {
  adaptOutletList,
  type OutletOptionViewModel,
} from "@features/branch-selector/model";
import { collectionContent } from "@shared/api/adapters/collection";

type CustomerHistorySection = "orders" | "complaints";

const customerHistoryOperation = Object.freeze({
  orders: "customerOrders",
  complaints: "customerComplaints",
} as const);

export async function loadCustomerDetail(
  locale: ApiLocale,
  customerId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "customers.detail",
      path: generatedOperationPath("getCustomer", {
        path: { id: customerId },
      }),
      locale,
      parseData: adaptCustomerDetail,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadCustomerHistory(
  locale: ApiLocale,
  customerId: string,
  section: CustomerHistorySection,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: `customers.${section}`,
      path: generatedOperationPath(customerHistoryOperation[section], {
        path: { id: customerId },
      }),
      locale,
      parseData: parseRecords,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadCustomerRatings(
  locale: ApiLocale,
  customerId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "ratings.search-by-customer",
      path: generatedOperationPath("searchRatings", {
        query: { customerId, size: 100 },
      }),
      locale,
      parseData: parseRecords,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadCustomerAddresses(
  locale: ApiLocale,
  customerId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "customers.addresses",
      path: generatedOperationPath("list_6", { path: { id: customerId } }),
      locale,
      parseData: (data) => adaptCustomerAddresses(collectionContent(data)),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function assessCustomerAddressServiceability(
  locale: ApiLocale,
  customerId: string,
  addressId: string,
  outletId: string,
) {
  return (
    await apiRequest({
      operationKey: "customers.addresses.serviceability",
      path: generatedOperationPath("assessCustomerAddressServiceability", {
        path: { id: customerId, addressId },
        query: { outletId },
      }),
      locale,
      parseData: adaptServiceabilityAssessment,
      retryMode: "safe-read",
    })
  ).data;
}

export async function loadCustomerOutletChoices(
  locale: ApiLocale,
  companyId: string,
  brandId: string | null,
  signal?: AbortSignal,
): Promise<readonly OutletOptionViewModel[]> {
  const query = new URLSearchParams({ ikalCompanyId: companyId });
  if (brandId) query.set("brandId", brandId);
  return (
    await apiRequest({
      operationKey: "customers.addresses.outlets",
      path: generatedOperationPath("searchOutlets", { query }),
      locale,
      parseData: (data) => adaptOutletList(collectionContent(data)),
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}

export async function loadCustomerLoyalty(
  locale: ApiLocale,
  customerId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "loyalty.account.detail",
      path: generatedOperationPath("getManagementLoyaltyAccount", {
        path: { customerId },
      }),
      locale,
      parseData: adaptLoyaltyAccount,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadCustomerWallet(
  locale: ApiLocale,
  customerId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "wallet.account.detail",
      path: generatedOperationPath("getManagementWalletAccount", {
        path: { customerId },
      }),
      locale,
      parseData: adaptWalletAccount,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadCustomerPrivacyRequests(
  locale: ApiLocale,
  customerId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "customers.privacy-requests",
      path: generatedOperationPath("privacyRequests", {
        path: { id: customerId },
      }),
      locale,
      parseData: adaptPrivacyRequests,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadCustomerPrivacyRequest(
  locale: ApiLocale,
  customerId: string,
  requestId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "customers.privacy-request.detail",
      path: generatedOperationPath("getPrivacyRequest", {
        path: { id: customerId, requestId },
      }),
      locale,
      parseData: adaptPrivacyRequest,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function resolveCustomerPrivacyRequest(
  locale: ApiLocale,
  customerId: string,
  requestId: string,
  body: {
    readonly outcome: PrivacyRequestOutcome;
    readonly reason: string;
    readonly notes: string;
    readonly auditAcknowledged: true;
    readonly version: number;
  },
) {
  return (
    await apiRequest({
      operationKey: "customers.privacy-request.resolve",
      path: generatedOperationPath("resolvePrivacyRequest", {
        path: { id: customerId, requestId },
      }),
      locale,
      method: "POST",
      headers: { "Content-Type": "application/json" },
      idempotencyKey: crypto.randomUUID(),
      body: JSON.stringify(body),
      parseData: adaptPrivacyRequest,
    })
  ).data;
}

export type RatingModerationAction = "PUBLISH" | "HIDE" | "REJECT";

export async function moderateRating(
  locale: ApiLocale,
  ratingId: string,
  action: RatingModerationAction,
  reason: string,
) {
  const operation = {
    PUBLISH: "publishRating",
    HIDE: "hideRating",
    REJECT: "rejectRating",
  } as const;
  return (
    await apiRequest({
      operationKey: `ratings.${action.toLowerCase()}`,
      path: generatedOperationPath(operation[action], {
        path: { id: ratingId },
      }),
      locale,
      method: "POST",
      idempotencyKey: crypto.randomUUID(),
      ...(action === "PUBLISH"
        ? {}
        : {
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ reason: reason.trim() }),
          }),
      parseData: (value) => value,
    })
  ).data;
}

export const customerLoyaltyMutations = loyaltyMutations;

function parseRecords(value: unknown): readonly Record<string, unknown>[] {
  if (Array.isArray(value)) {
    return value.filter(
      (item): item is Record<string, unknown> =>
        typeof item === "object" && item !== null && !Array.isArray(item),
    );
  }
  if (typeof value === "object" && value !== null) {
    const content = (value as Record<string, unknown>)["content"];
    if (Array.isArray(content)) {
      return parseRecords(content);
    }
  }
  return [];
}
