import type { CurrentScope } from "@shared/scope/current-scope";

type Json = Record<string, unknown>;
const object = (value: unknown): Json => {
  if (typeof value !== "object" || value === null || Array.isArray(value))
    throw new TypeError("Expected an object");
  return value as Json;
};
const text = (value: unknown, name: string): string => {
  if (typeof value !== "string") throw new TypeError(`Invalid ${name}`);
  return value;
};
const number = (value: unknown, name: string): number => {
  if (typeof value !== "number" || !Number.isFinite(value))
    throw new TypeError(`Invalid ${name}`);
  return value;
};
const optionalText = (value: unknown): string | null =>
  typeof value === "string" ? value : null;

export interface LoyaltyRule {
  readonly id: string;
  readonly code: string;
  readonly ruleVersion: number;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly ruleType: string;
  readonly pointsPerSar: string | null;
  readonly sarPerPoint: string | null;
  readonly minimumPoints: number;
  readonly expiryDays: number | null;
  readonly scopeType: string;
  readonly scopeId: string | null;
  readonly validFrom: string;
  readonly validTo: string | null;
  readonly status: string;
  readonly version: number;
}
export interface LoyaltyTier {
  readonly id: string;
  readonly code: string;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly thresholdPoints: number;
  readonly benefits: Readonly<Json>;
  readonly status: string;
  readonly version: number;
}
export interface CustomerChoice {
  readonly id: string;
  readonly displayName: string;
  readonly maskedPhone: string;
  readonly status: string;
}
export interface LoyaltyLedgerRow {
  readonly id: string;
  readonly transactionType: string;
  readonly points: number;
  readonly sourceType: string;
  readonly sourceId: string;
  readonly reason: string;
  readonly auditReference: string;
  readonly expiresAt: string | null;
  readonly occurredAt: string;
}
export interface WalletLedgerRow {
  readonly id: string;
  readonly transactionType: string;
  readonly amount: string;
  readonly currency: string;
  readonly sourceType: string;
  readonly sourceId: string;
  readonly reason: string;
  readonly auditReference: string;
  readonly occurredAt: string;
}
export interface LoyaltyAccount {
  readonly accountId: string;
  readonly customerId: string;
  readonly pointsBalance: number;
  readonly lifetimePointsEarned: number;
  readonly lifetimePointsRedeemed: number;
  readonly nextTierPoints: number | null;
  readonly reconciled: boolean;
  readonly ledger: readonly LoyaltyLedgerRow[];
}
export interface WalletAccount {
  readonly accountId: string;
  readonly customerId: string;
  readonly currency: string;
  readonly balance: string;
  readonly reconciled: boolean;
  readonly ledger: readonly WalletLedgerRow[];
}

export const adaptRule = (value: unknown): LoyaltyRule => {
  const v = object(value);
  return Object.freeze({
    id: text(v["id"], "rule id"),
    code: text(v["code"], "rule code"),
    ruleVersion: number(v["ruleVersion"], "rule version"),
    nameEn: text(v["nameEn"], "English name"),
    nameAr: text(v["nameAr"], "Arabic name"),
    ruleType: text(v["ruleType"], "rule type"),
    pointsPerSar: optionalText(v["pointsPerSar"]),
    sarPerPoint: optionalText(v["sarPerPoint"]),
    minimumPoints: number(v["minimumPoints"], "minimum points"),
    expiryDays: typeof v["expiryDays"] === "number" ? v["expiryDays"] : null,
    scopeType: text(v["scopeType"], "scope type"),
    scopeId: optionalText(v["scopeId"]),
    validFrom: text(v["validFrom"], "valid from"),
    validTo: optionalText(v["validTo"]),
    status: text(v["status"], "status"),
    version: number(v["version"], "version"),
  });
};
export const adaptTier = (value: unknown): LoyaltyTier => {
  const v = object(value);
  return Object.freeze({
    id: text(v["id"], "tier id"),
    code: text(v["code"], "tier code"),
    nameEn: text(v["nameEn"], "English name"),
    nameAr: text(v["nameAr"], "Arabic name"),
    thresholdPoints: number(v["thresholdPoints"], "threshold"),
    benefits: Object.freeze(object(v["benefits"])),
    status: text(v["status"], "status"),
    version: number(v["version"], "version"),
  });
};
export const adaptCustomerChoices = (
  value: unknown,
): readonly CustomerChoice[] => {
  if (!Array.isArray(value)) throw new TypeError("Expected customer choices");
  return Object.freeze(
    value.map((item) => {
      const v = object(item);
      return Object.freeze({
        id: text(v["id"], "customer id"),
        displayName: text(v["displayName"], "customer name"),
        maskedPhone: text(v["maskedPhone"], "masked phone"),
        status: text(v["status"], "customer status"),
      });
    }),
  );
};
const adaptLoyaltyLedger = (value: unknown): LoyaltyLedgerRow => {
  const v = object(value);
  return Object.freeze({
    id: text(v["id"], "entry id"),
    transactionType: text(v["transactionType"], "transaction type"),
    points: number(v["points"], "points"),
    sourceType: text(v["sourceType"], "source type"),
    sourceId: text(v["sourceId"], "source id"),
    reason: text(v["reason"], "reason"),
    auditReference: text(v["auditReference"], "audit reference"),
    expiresAt: optionalText(v["expiresAt"]),
    occurredAt: text(v["occurredAt"], "occurred at"),
  });
};
export const adaptLoyaltyAccount = (value: unknown): LoyaltyAccount => {
  const v = object(value);
  return Object.freeze({
    accountId: text(v["accountId"], "account id"),
    customerId: text(v["customerId"], "customer id"),
    pointsBalance: number(v["pointsBalance"], "points balance"),
    lifetimePointsEarned: number(v["lifetimePointsEarned"], "earned points"),
    lifetimePointsRedeemed: number(
      v["lifetimePointsRedeemed"],
      "redeemed points",
    ),
    nextTierPoints:
      typeof v["nextTierPoints"] === "number" ? v["nextTierPoints"] : null,
    reconciled: v["reconciled"] === true,
    ledger: Object.freeze(
      (Array.isArray(v["ledger"]) ? v["ledger"] : []).map(adaptLoyaltyLedger),
    ),
  });
};
const adaptWalletLedger = (value: unknown): WalletLedgerRow => {
  const v = object(value);
  return Object.freeze({
    id: text(v["id"], "entry id"),
    transactionType: text(v["transactionType"], "transaction type"),
    amount: text(v["amount"], "amount"),
    currency: text(v["currency"], "currency"),
    sourceType: text(v["sourceType"], "source type"),
    sourceId: text(v["sourceId"], "source id"),
    reason: text(v["reason"], "reason"),
    auditReference: text(v["auditReference"], "audit reference"),
    occurredAt: text(v["occurredAt"], "occurred at"),
  });
};
export const adaptWalletAccount = (value: unknown): WalletAccount => {
  const v = object(value);
  return Object.freeze({
    accountId: text(v["accountId"], "account id"),
    customerId: text(v["customerId"], "customer id"),
    currency: text(v["currency"], "currency"),
    balance: text(v["balance"], "balance"),
    reconciled: v["reconciled"] === true,
    ledger: Object.freeze(
      (Array.isArray(v["ledger"]) ? v["ledger"] : []).map(adaptWalletLedger),
    ),
  });
};

export function loyaltySettingsQueryKey(
  scope: CurrentScope,
  search = "",
  customerId: string | null = null,
) {
  return Object.freeze([
    "loyalty-settings",
    scope.company?.id ?? "",
    scope.brand?.id ?? "",
    scope.salesChannel?.id ?? "",
    search,
    customerId ?? "",
  ] as const);
}

export function parseTierBenefitsJson(value: string): Readonly<Json> {
  return Object.freeze(object(JSON.parse(value)));
}
