import { collectionContent } from "@shared/api/adapters/collection";
import {
  generatedOperationPath,
  type GeneratedSchema,
} from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import type { CurrentScope } from "@shared/scope/current-scope";
import { Scope } from "@shared/scope/scope-catalogue";
import {
  adaptCustomerChoices,
  adaptLoyaltyAccount,
  adaptRule,
  adaptTier,
  adaptWalletAccount,
} from "./model";

export type RuleWrite = GeneratedSchema<"RuleWriteRequest">;
export type TierCreate = GeneratedSchema<"TierCreateRequest">;
export type TierWrite = GeneratedSchema<"TierWriteRequest">;
export type PointsAdjustment = GeneratedSchema<"PointsAdjustmentRequest">;
export type WalletAdjustment = GeneratedSchema<"WalletAdjustmentRequest">;
export interface LoyaltyReadAccess {
  readonly loyalty: boolean;
  readonly wallet: boolean;
}
const fullReadAccess: LoyaltyReadAccess = Object.freeze({
  loyalty: true,
  wallet: true,
});
const headers = { "Content-Type": "application/json" } as const;
const list = (value: unknown) => {
  const result = collectionContent(value);
  if (!Array.isArray(result)) throw new TypeError("Expected a collection");
  return result as unknown[];
};
async function mutate<T>(
  locale: ApiLocale,
  operationKey: string,
  path: `/${string}`,
  method: "POST" | "PATCH",
  body: unknown,
  parseData: (value: unknown) => T,
): Promise<T> {
  return (
    await apiRequest({
      operationKey,
      path,
      locale,
      method,
      headers,
      body: JSON.stringify(body),
      parseData,
      retryMode: "none",
    })
  ).data;
}

export async function loadLoyaltySettings(
  locale: ApiLocale,
  scope: CurrentScope,
  search: string,
  customerId: string | null,
  signal?: AbortSignal,
  access: LoyaltyReadAccess = fullReadAccess,
) {
  const customerQuery = new URLSearchParams();
  if (search.trim()) customerQuery.set("query", search.trim());
  const [rules, tiers, customers] = await Promise.all([
    access.loyalty
      ? apiRequest({
          operationKey: "loyalty.rules.search",
          path: generatedOperationPath("searchLoyaltyRules"),
          locale,
          parseData: (value) => Object.freeze(list(value).map(adaptRule)),
          retryMode: "safe-read",
          ...(signal ? { signal } : {}),
        }).then((response) => response.data)
      : Promise.resolve(
          Object.freeze([]) as readonly ReturnType<typeof adaptRule>[],
        ),
    access.loyalty
      ? apiRequest({
          operationKey: "loyalty.tiers.list",
          path: generatedOperationPath("listLoyaltyTiers"),
          locale,
          parseData: (value) => Object.freeze(list(value).map(adaptTier)),
          retryMode: "safe-read",
          ...(signal ? { signal } : {}),
        }).then((response) => response.data)
      : Promise.resolve(
          Object.freeze([]) as readonly ReturnType<typeof adaptTier>[],
        ),
    apiRequest({
      operationKey: "loyalty.customer.selector",
      path: generatedOperationPath("searchLoyaltyCustomers", {
        query: customerQuery,
      }),
      locale,
      parseData: (value) => adaptCustomerChoices(list(value)),
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    }),
  ]);
  const scopedRules = rules.filter((rule) => ruleAppliesToScope(rule, scope));
  if (customerId === null)
    return {
      rules: scopedRules,
      tiers,
      customers: customers.data,
      loyalty: null,
      wallet: null,
    };
  const [loyalty, wallet] = await Promise.all([
    access.loyalty
      ? apiRequest({
          operationKey: "loyalty.account.detail",
          path: generatedOperationPath("getManagementLoyaltyAccount", {
            path: { customerId },
          }),
          locale,
          parseData: adaptLoyaltyAccount,
          retryMode: "safe-read",
          ...(signal ? { signal } : {}),
        }).then((response) => response.data)
      : Promise.resolve(null),
    access.wallet
      ? apiRequest({
          operationKey: "wallet.account.detail",
          path: generatedOperationPath("getManagementWalletAccount", {
            path: { customerId },
          }),
          locale,
          parseData: adaptWalletAccount,
          retryMode: "safe-read",
          ...(signal ? { signal } : {}),
        }).then((response) => response.data)
      : Promise.resolve(null),
  ]);
  return {
    rules: scopedRules,
    tiers,
    customers: customers.data,
    loyalty,
    wallet,
  };
}

function ruleAppliesToScope(
  rule: ReturnType<typeof adaptRule>,
  scope: CurrentScope,
): boolean {
  if (rule.scopeType === Scope.IkalCompany) return true;
  if (rule.scopeType === Scope.Brand) return rule.scopeId === scope.brand?.id;
  if (rule.scopeType === Scope.SalesChannel)
    return rule.scopeId === scope.salesChannel?.id;
  return false;
}

export const loyaltyMutations = Object.freeze({
  createRule: (locale: ApiLocale, body: RuleWrite) =>
    mutate(
      locale,
      "loyalty.rule.create",
      generatedOperationPath("createLoyaltyRule"),
      "POST",
      body,
      adaptRule,
    ),
  updateRule: (locale: ApiLocale, id: string, body: RuleWrite) =>
    mutate(
      locale,
      "loyalty.rule.update",
      generatedOperationPath("updateLoyaltyRule", { path: { id } }),
      "PATCH",
      body,
      adaptRule,
    ),
  transitionRule: (
    locale: ApiLocale,
    id: string,
    active: boolean,
    version: number,
    reason: string,
  ) =>
    mutate(
      locale,
      `loyalty.rule.${active ? "activate" : "deactivate"}`,
      generatedOperationPath(
        active ? "activateLoyaltyRule" : "deactivateLoyaltyRule",
        { path: { id } },
      ),
      "POST",
      { version, reason },
      adaptRule,
    ),
  createTier: (locale: ApiLocale, body: TierCreate) =>
    mutate(
      locale,
      "loyalty.tier.create",
      generatedOperationPath("createLoyaltyTier"),
      "POST",
      body,
      adaptTier,
    ),
  updateTier: (locale: ApiLocale, id: string, body: TierWrite) =>
    mutate(
      locale,
      "loyalty.tier.update",
      generatedOperationPath("updateLoyaltyTier", { path: { id } }),
      "PATCH",
      body,
      adaptTier,
    ),
  adjustPoints: (
    locale: ApiLocale,
    customerId: string,
    body: PointsAdjustment,
  ) =>
    mutate(
      locale,
      "loyalty.account.points-adjust",
      generatedOperationPath("adjustLoyaltyPoints", { path: { customerId } }),
      "POST",
      body,
      adaptLoyaltyAccount,
    ),
  adjustWallet: (
    locale: ApiLocale,
    customerId: string,
    body: WalletAdjustment,
  ) =>
    mutate(
      locale,
      "wallet.balance.adjust",
      generatedOperationPath("adjustWalletBalance", { path: { customerId } }),
      "POST",
      body,
      adaptWalletAccount,
    ),
  runExpiry: (locale: ApiLocale, asOf: string) =>
    mutate(
      locale,
      "loyalty.expiry.run",
      generatedOperationPath("runLoyaltyExpiry", { query: { asOf } }),
      "POST",
      {},
      (value) => {
        if (typeof value !== "number")
          throw new TypeError("Invalid expiry count");
        return value;
      },
    ),
});
