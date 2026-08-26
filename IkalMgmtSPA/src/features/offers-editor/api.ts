import { collectionContent } from "@shared/api/adapters/collection";
import {
  generatedOperationPath,
  type GeneratedSchema,
} from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import {
  adaptCampaign,
  adaptCampaignOptions,
  adaptCoupon,
  adaptRedemption,
  adaptSimulation,
} from "./model";

type CampaignWrite = GeneratedSchema<"CampaignWriteRequest">;
type Simulation = GeneratedSchema<"SimulationRequest">;
type CouponCreate = GeneratedSchema<"CouponCreateRequest">;
type CouponBatch = GeneratedSchema<"CouponBatchRequest">;
const jsonHeaders = { "Content-Type": "application/json" } as const;

function list(value: unknown): readonly unknown[] {
  const content = collectionContent(value);
  if (!Array.isArray(content)) throw new TypeError("Expected a collection");
  return content;
}

async function mutation<T>(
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
      headers: jsonHeaders,
      body: JSON.stringify(body),
      parseData,
      retryMode: "none",
    })
  ).data;
}

export async function loadCampaigns(
  locale: ApiLocale,
  brandId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "promotion.campaign.search",
      path: generatedOperationPath("searchPromotionCampaigns", {
        query: { brandId },
      }),
      locale,
      parseData: (value) => Object.freeze(list(value).map(adaptCampaign)),
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}

export async function loadCampaign(
  locale: ApiLocale,
  id: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "promotion.campaign.detail",
      path: generatedOperationPath("getPromotionCampaign", { path: { id } }),
      locale,
      parseData: adaptCampaign,
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}

export async function loadCampaignOptions(
  locale: ApiLocale,
  brandId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "promotion.campaign.options",
      path: generatedOperationPath("getPromotionCampaignOptions", {
        query: { brandId },
      }),
      locale,
      parseData: adaptCampaignOptions,
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}

export const createCampaign = (locale: ApiLocale, body: CampaignWrite) =>
  mutation(
    locale,
    "promotion.campaign.create",
    generatedOperationPath("createPromotionCampaign"),
    "POST",
    body,
    adaptCampaign,
  );
export const updateCampaign = (
  locale: ApiLocale,
  id: string,
  body: CampaignWrite,
) =>
  mutation(
    locale,
    "promotion.campaign.update",
    generatedOperationPath("updatePromotionCampaign", { path: { id } }),
    "PATCH",
    body,
    adaptCampaign,
  );
export const simulateCampaign = (
  locale: ApiLocale,
  id: string,
  body: Simulation,
) =>
  mutation(
    locale,
    "promotion.campaign.simulate",
    generatedOperationPath("simulatePromotionCampaign", { path: { id } }),
    "POST",
    body,
    adaptSimulation,
  );
export const publishCampaign = (
  locale: ApiLocale,
  id: string,
  version: number,
) =>
  mutation(
    locale,
    "promotion.campaign.publish",
    generatedOperationPath("publishPromotionCampaign", { path: { id } }),
    "POST",
    { confirmation: "PUBLISH", version },
    adaptCampaign,
  );
export const deactivateCampaign = (
  locale: ApiLocale,
  id: string,
  reason: string,
) =>
  mutation(
    locale,
    "promotion.campaign.deactivate",
    generatedOperationPath("deactivatePromotionCampaign", { path: { id } }),
    "POST",
    { reason },
    adaptCampaign,
  );

export async function loadCoupons(
  locale: ApiLocale,
  promotionId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "promotion.coupon.search",
      path: generatedOperationPath("searchPromotionCoupons", {
        query: { promotionId },
      }),
      locale,
      parseData: (value) => Object.freeze(list(value).map(adaptCoupon)),
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}
export const createCoupon = (locale: ApiLocale, body: CouponCreate) =>
  mutation(
    locale,
    "promotion.coupon.create",
    generatedOperationPath("createPromotionCoupon"),
    "POST",
    body,
    adaptCoupon,
  );
export const createCouponBatch = (locale: ApiLocale, body: CouponBatch) =>
  mutation(
    locale,
    "promotion.coupon.batch.create",
    generatedOperationPath("createPromotionCouponBatch"),
    "POST",
    body,
    (value) => value,
  );
export const deactivateCoupon = (
  locale: ApiLocale,
  id: string,
  reason: string,
) =>
  mutation(
    locale,
    "promotion.coupon.deactivate",
    generatedOperationPath("deactivatePromotionCoupon", { path: { id } }),
    "POST",
    { reason },
    adaptCoupon,
  );
export async function loadRedemptions(
  locale: ApiLocale,
  promotionId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "promotion.redemption.search",
      path: generatedOperationPath("searchPromotionCouponRedemptions", {
        query: { promotionId },
      }),
      locale,
      parseData: (value) => Object.freeze(list(value).map(adaptRedemption)),
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}
