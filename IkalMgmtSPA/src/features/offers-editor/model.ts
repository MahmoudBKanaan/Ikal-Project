import type { CurrentScope } from "@shared/scope/current-scope";

export interface CampaignViewModel {
  readonly id: string;
  readonly brandId: string;
  readonly salesChannelId: string | null;
  readonly salesChannelName: Readonly<{ en: string | null; ar: string | null }>;
  readonly code: string;
  readonly titleEn: string;
  readonly titleAr: string;
  readonly descriptionEn: string;
  readonly descriptionAr: string;
  readonly promotionType: string;
  readonly discountType: string;
  readonly discountValue: string;
  readonly minimumSubtotal: string;
  readonly priority: number;
  readonly combinable: boolean;
  readonly automaticApply: boolean;
  readonly menuItems: readonly CampaignOptionViewModel[];
  readonly audienceType: string;
  readonly audienceSegmentCode: string | null;
  readonly conditions: unknown;
  readonly effectRules: unknown;
  readonly startsAt: string;
  readonly endsAt: string | null;
  readonly perCustomerLimit: number | null;
  readonly totalRedemptionLimit: number | null;
  readonly status: string;
  readonly version: number;
}

export interface CampaignOptionViewModel {
  readonly value: string;
  readonly label: Readonly<{ en: string; ar: string }>;
}

export interface CampaignOptionsViewModel {
  readonly salesChannels: readonly CampaignOptionViewModel[];
  readonly menuItems: readonly CampaignOptionViewModel[];
  readonly audienceSegments: readonly CampaignOptionViewModel[];
}

export interface CouponViewModel {
  readonly id: string;
  readonly code: string;
  readonly startsAt: string;
  readonly endsAt: string | null;
  readonly totalRedemptionLimit: number;
  readonly perCustomerLimit: number;
  readonly redeemedCount: number;
  readonly status: string;
  readonly version: number;
}

export interface RedemptionViewModel {
  readonly id: string;
  readonly couponCode: string;
  readonly customerId: string;
  readonly orderId: string;
  readonly discountAmount: string;
  readonly status: string;
  readonly redeemedAt: string;
}

export interface SimulationViewModel {
  readonly campaignId: string;
  readonly eligible: boolean;
  readonly reasons: readonly string[];
  readonly discountAmount: string;
  readonly wouldStack: boolean;
  readonly evaluatedStatus: string;
}

type JsonRecord = Readonly<Record<string, unknown>>;
const record = (value: unknown): JsonRecord => {
  if (typeof value !== "object" || value === null || Array.isArray(value))
    throw new TypeError("Invalid offer response");
  return value as JsonRecord;
};
const string = (value: unknown, name: string): string => {
  if (typeof value !== "string") throw new TypeError(`${name} is required`);
  return value;
};
const nullableString = (value: unknown): string | null =>
  typeof value === "string" ? value : null;
const number = (value: unknown, name: string): number => {
  if (typeof value !== "number") throw new TypeError(`${name} is required`);
  return value;
};

export function adaptCampaign(value: unknown): CampaignViewModel {
  const item = record(value);
  const rawMenuItems = item["menuItems"];
  const menuItems = Array.isArray(rawMenuItems)
    ? rawMenuItems.map(adaptCampaignOption)
    : nullableString(item["menuItemId"]) === null
      ? []
      : [
          Object.freeze({
            value: string(item["menuItemId"], "menuItemId"),
            label: Object.freeze({
              en:
                nullableString(item["menuItemNameEn"]) ??
                string(item["menuItemId"], "menuItemId"),
              ar:
                nullableString(item["menuItemNameAr"]) ??
                string(item["menuItemId"], "menuItemId"),
            }),
          }),
        ];
  return Object.freeze({
    id: string(item["id"], "id"),
    brandId: string(item["brandId"], "brandId"),
    salesChannelId: nullableString(item["salesChannelId"]),
    salesChannelName: Object.freeze({
      en: nullableString(item["salesChannelNameEn"]),
      ar: nullableString(item["salesChannelNameAr"]),
    }),
    code: string(item["code"], "code"),
    titleEn: string(item["titleEn"], "titleEn"),
    titleAr: string(item["titleAr"], "titleAr"),
    descriptionEn: string(item["descriptionEn"], "descriptionEn"),
    descriptionAr: string(item["descriptionAr"], "descriptionAr"),
    promotionType: string(item["promotionType"], "promotionType"),
    discountType: string(item["discountType"], "discountType"),
    discountValue: string(item["discountValue"], "discountValue"),
    minimumSubtotal: string(item["minimumSubtotal"], "minimumSubtotal"),
    priority: number(item["priority"], "priority"),
    combinable: item["combinable"] === true,
    automaticApply: item["automaticApply"] === true,
    menuItems: Object.freeze(menuItems),
    audienceType: string(item["audienceType"], "audienceType"),
    audienceSegmentCode: nullableString(item["audienceSegmentCode"]),
    conditions: item["conditions"] ?? {},
    effectRules: item["effectRules"] ?? {},
    startsAt: string(item["startsAt"], "startsAt"),
    endsAt: nullableString(item["endsAt"]),
    perCustomerLimit:
      typeof item["perCustomerLimit"] === "number"
        ? item["perCustomerLimit"]
        : null,
    totalRedemptionLimit:
      typeof item["totalRedemptionLimit"] === "number"
        ? item["totalRedemptionLimit"]
        : null,
    status: string(item["status"], "status"),
    version: number(item["version"], "version"),
  });
}

const adaptCampaignOption = (value: unknown): CampaignOptionViewModel => {
  const item = record(value);
  return Object.freeze({
    value: string(item["value"], "value"),
    label: Object.freeze({
      en: string(item["labelEn"], "labelEn"),
      ar: string(item["labelAr"], "labelAr"),
    }),
  });
};

export function adaptCampaignOptions(value: unknown): CampaignOptionsViewModel {
  const options = record(value);
  const collection = (name: string) => {
    const items = options[name];
    if (!Array.isArray(items)) throw new TypeError(`${name} is required`);
    return Object.freeze(items.map(adaptCampaignOption));
  };
  return Object.freeze({
    salesChannels: collection("salesChannels"),
    menuItems: collection("menuItems"),
    audienceSegments: collection("audienceSegments"),
  });
}

export function adaptCoupon(value: unknown): CouponViewModel {
  const item = record(value);
  return Object.freeze({
    id: string(item["id"], "id"),
    code: string(item["code"], "code"),
    startsAt: string(item["startsAt"], "startsAt"),
    endsAt: nullableString(item["endsAt"]),
    totalRedemptionLimit: number(
      item["totalRedemptionLimit"],
      "totalRedemptionLimit",
    ),
    perCustomerLimit: number(item["perCustomerLimit"], "perCustomerLimit"),
    redeemedCount: number(item["redeemedCount"], "redeemedCount"),
    status: string(item["status"], "status"),
    version: number(item["version"], "version"),
  });
}

export function adaptRedemption(value: unknown): RedemptionViewModel {
  const item = record(value);
  return Object.freeze({
    id: string(item["id"], "id"),
    couponCode: string(item["couponCode"], "couponCode"),
    customerId: string(item["customerId"], "customerId"),
    orderId: string(item["orderId"], "orderId"),
    discountAmount: string(item["discountAmount"], "discountAmount"),
    status: string(item["status"], "status"),
    redeemedAt: string(item["redeemedAt"], "redeemedAt"),
  });
}

export function adaptSimulation(value: unknown): SimulationViewModel {
  const item = record(value);
  const reasons = item["reasons"];
  if (
    !Array.isArray(reasons) ||
    reasons.some((reason) => typeof reason !== "string")
  )
    throw new TypeError("Simulation reasons are invalid");
  return Object.freeze({
    campaignId: string(item["campaignId"], "campaignId"),
    eligible: item["eligible"] === true,
    reasons: Object.freeze(reasons),
    discountAmount: string(item["discountAmount"], "discountAmount"),
    wouldStack: item["wouldStack"] === true,
    evaluatedStatus: string(item["evaluatedStatus"], "evaluatedStatus"),
  });
}

export function offersEditorQueryKey(
  scope: CurrentScope,
  campaignId: string | null = null,
) {
  return [
    "offers",
    "editor",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    campaignId,
  ] as const;
}

export const offersAuthorityPolicy = Object.freeze({
  browserCalculatesEligibility: false,
  browserCalculatesDiscountedTotals: false,
  simulationRequiresServerValidation: true,
  publicationRequiresExplicitConfirmation: true,
});
