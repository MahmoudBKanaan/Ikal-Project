import { ApiContractError } from "@shared/api/contracts/api-response";
import type { CurrentScope } from "@shared/scope/current-scope";

export type PlatformOrderView = "queue" | "detail" | "map" | "reprocess";
export type PlatformOrderStatus =
  "RECEIVED" | "PROCESSING" | "PROCESSED" | "FAILED";

export interface PlatformOrderSummary {
  readonly id: string;
  readonly providerCode: string;
  readonly externalEventId: string;
  readonly externalOrderId: string;
  readonly eventSequence: string | null;
  readonly providerOccurredAt: string | null;
  readonly status: PlatformOrderStatus;
  readonly orderId: string | null;
  readonly processingAttemptCount: number;
  readonly failureCode: string | null;
  readonly eventDisposition:
    "ACCEPTED" | "OUT_OF_ORDER" | "DUPLICATE_EXTERNAL_ID";
  readonly createdAt: string;
}

export interface MappingValidation {
  readonly valid: boolean;
  readonly issue: string | null;
  readonly brandId: string | null;
  readonly outletId: string | null;
  readonly itemCount: number;
}

export interface PlatformOrderDetail {
  readonly summary: PlatformOrderSummary;
  readonly salesChannelId: string;
  readonly integrationAccountId: string | null;
  readonly payloadHash: string;
  readonly lastError: string | null;
  readonly lastAttemptAt: string | null;
  readonly rawPayloadAuthorized: boolean;
  readonly rawPayload: unknown;
  readonly mappingValidation: MappingValidation;
}

const object = (value: unknown, name: string): Record<string, unknown> => {
  if (typeof value !== "object" || value === null || Array.isArray(value))
    throw new ApiContractError(`${name} must be an object`);
  return value as Record<string, unknown>;
};
const text = (value: unknown, name: string): string => {
  if (typeof value !== "string" || value.length === 0)
    throw new ApiContractError(`${name} must be a non-empty string`);
  return value;
};
const optionalText = (value: unknown): string | null =>
  typeof value === "string" && value.length > 0 ? value : null;
const number = (value: unknown, name: string): number => {
  if (typeof value !== "number" || !Number.isSafeInteger(value) || value < 0)
    throw new ApiContractError(`${name} must be a non-negative integer`);
  return value;
};

export function adaptPlatformOrderSummary(
  value: unknown,
): PlatformOrderSummary {
  const v = object(value, "platform order summary");
  const status = text(v["status"], "status");
  if (!["RECEIVED", "PROCESSING", "PROCESSED", "FAILED"].includes(status))
    throw new ApiContractError("platform order status is invalid");
  const disposition = text(
    v["eventDisposition"] ?? "ACCEPTED",
    "eventDisposition",
  );
  if (
    !["ACCEPTED", "OUT_OF_ORDER", "DUPLICATE_EXTERNAL_ID"].includes(disposition)
  )
    throw new ApiContractError("platform order disposition is invalid");
  const sequence = v["eventSequence"];
  return Object.freeze({
    id: text(v["id"], "id"),
    providerCode: text(v["providerCode"], "providerCode"),
    externalEventId: text(v["externalEventId"], "externalEventId"),
    externalOrderId: text(v["externalOrderId"], "externalOrderId"),
    eventSequence:
      typeof sequence === "number" || typeof sequence === "string"
        ? sequence.toString()
        : null,
    providerOccurredAt: optionalText(v["providerOccurredAt"]),
    status: status as PlatformOrderStatus,
    orderId: optionalText(v["orderId"]),
    processingAttemptCount: number(
      v["processingAttemptCount"],
      "processingAttemptCount",
    ),
    failureCode: optionalText(v["failureCode"]),
    eventDisposition: disposition as PlatformOrderSummary["eventDisposition"],
    createdAt: text(v["createdAt"], "createdAt"),
  });
}

export function adaptPlatformOrderQueue(
  value: unknown,
): readonly PlatformOrderSummary[] {
  const content = Array.isArray(value)
    ? value
    : object(value, "platform order page")["content"];
  if (!Array.isArray(content))
    throw new ApiContractError("platform order content must be an array");
  return Object.freeze(content.map(adaptPlatformOrderSummary));
}

export function adaptPlatformOrderDetail(value: unknown): PlatformOrderDetail {
  const v = object(value, "platform order detail");
  const mapping = object(v["mappingValidation"], "mappingValidation");
  if (typeof mapping["valid"] !== "boolean")
    throw new ApiContractError("mappingValidation.valid must be boolean");
  return Object.freeze({
    summary: adaptPlatformOrderSummary(v["summary"]),
    salesChannelId: text(v["salesChannelId"], "salesChannelId"),
    integrationAccountId: optionalText(v["integrationAccountId"]),
    payloadHash: text(v["payloadHash"], "payloadHash"),
    lastError: optionalText(v["lastError"]),
    lastAttemptAt: optionalText(v["lastAttemptAt"]),
    rawPayloadAuthorized: v["rawPayloadAuthorized"] === true,
    rawPayload: v["rawPayload"] ?? null,
    mappingValidation: Object.freeze({
      valid: mapping["valid"],
      issue: optionalText(mapping["issue"]),
      brandId: optionalText(mapping["brandId"]),
      outletId: optionalText(mapping["outletId"]),
      itemCount: number(mapping["itemCount"], "mappingValidation.itemCount"),
    }),
  });
}

export const platformOrderQueryKey = (
  scope: CurrentScope,
  view: PlatformOrderView,
  id: string | null,
) => ["platform-orders", scope.company?.id ?? "none", view, id] as const;
