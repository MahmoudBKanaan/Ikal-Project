import { apiRequest, dangerousApiMutation } from "@shared/api/client/request";
import { collectionContent } from "@shared/api/adapters/collection";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import {
  adaptCourier,
  adaptCarrierAssignmentPolicy,
  adaptDelivery,
  adaptDeliveryDetail,
  adaptDeliveryZone,
  type CourierViewModel,
  type CarrierAssignmentPolicyViewModel,
  type DeliveryBoardViewModel,
  type DeliveryDetailViewModel,
  type DeliveryZoneViewModel,
} from "./model";

function list<T>(value: unknown, adapt: (entry: unknown) => T): readonly T[] {
  const content = collectionContent(value);
  if (!Array.isArray(content))
    throw new TypeError("delivery search response must be an array");
  return Object.freeze(content.map(adapt));
}
async function readList<T>(
  locale: ApiLocale,
  operationId:
    "searchDeliveries" | "searchDeliveryZones" | "searchDeliveryCarriers",
  outletId: string | undefined,
  adapt: (entry: unknown) => T,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: `delivery.${operationId}`,
      path: generatedOperationPath(operationId, {
        query: outletId === undefined ? {} : { outletId },
      }),
      locale,
      parseData: (value) => list(value, adapt),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}
export async function loadDeliveryBoard(
  locale: ApiLocale,
  outletId?: string,
  signal?: AbortSignal,
): Promise<DeliveryBoardViewModel> {
  const [deliveries, zones, couriers] = await Promise.all([
    readList(locale, "searchDeliveries", outletId, adaptDelivery, signal),
    readList(
      locale,
      "searchDeliveryZones",
      outletId,
      adaptDeliveryZone,
      signal,
    ),
    readList(locale, "searchDeliveryCarriers", outletId, adaptCourier, signal),
  ]);
  return Object.freeze({ deliveries, zones, couriers });
}

export async function loadDeliveryDetail(
  locale: ApiLocale,
  id: string,
  signal?: AbortSignal,
): Promise<DeliveryDetailViewModel> {
  return (
    await apiRequest({
      operationKey: "delivery.detail",
      path: generatedOperationPath("getDelivery", { path: { id } }),
      locale,
      parseData: adaptDeliveryDetail,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function saveDeliveryZone(
  locale: ApiLocale,
  request: Record<string, unknown>,
  id?: string,
): Promise<DeliveryZoneViewModel> {
  return (
    await dangerousApiMutation({
      operationKey:
        id === undefined ? "delivery.zone.create" : "delivery.zone.update",
      path:
        id === undefined
          ? generatedOperationPath("createDeliveryZone")
          : generatedOperationPath("updateDeliveryZone", { path: { id } }),
      locale,
      method: id === undefined ? "POST" : "PATCH",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(request),
      parseData: adaptDeliveryZone,
      replayProtection: {
        kind: "idempotency-key",
        value: crypto.randomUUID(),
      },
    })
  ).data;
}

export async function loadCarrierAssignmentPolicy(
  locale: ApiLocale,
  outletId: string,
  signal?: AbortSignal,
): Promise<CarrierAssignmentPolicyViewModel> {
  return (
    await apiRequest({
      operationKey: "delivery.carrier-assignment-policy.read",
      path: generatedOperationPath("getCarrierAssignmentPolicy", {
        query: { outletId },
      }),
      locale,
      parseData: adaptCarrierAssignmentPolicy,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function saveDeliveryCarrier(
  locale: ApiLocale,
  request: Record<string, unknown>,
  id?: string,
): Promise<CourierViewModel> {
  return (
    await dangerousApiMutation({
      operationKey:
        id === undefined
          ? "delivery.courier.create"
          : "delivery.courier.update",
      path:
        id === undefined
          ? generatedOperationPath("createDeliveryCarrier")
          : generatedOperationPath("updateDeliveryCarrier", { path: { id } }),
      locale,
      method: id === undefined ? "POST" : "PATCH",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(request),
      parseData: adaptCourier,
      replayProtection: {
        kind: "idempotency-key",
        value: crypto.randomUUID(),
      },
    })
  ).data;
}

export async function deleteDeliveryCarrier(
  locale: ApiLocale,
  id: string,
  version: number,
): Promise<CourierViewModel> {
  return (
    await dangerousApiMutation({
      operationKey: "delivery.carrier.delete",
      path: generatedOperationPath("deleteDeliveryCarrier", {
        path: { id },
        query: { version },
      }),
      locale,
      method: "DELETE",
      parseData: adaptCourier,
      replayProtection: {
        kind: "idempotency-key",
        value: crypto.randomUUID(),
      },
    })
  ).data;
}

export async function saveCarrierAssignmentPolicy(
  locale: ApiLocale,
  request: Record<string, unknown>,
): Promise<CarrierAssignmentPolicyViewModel> {
  return (
    await dangerousApiMutation({
      operationKey: "delivery.carrier-assignment-policy.update",
      path: generatedOperationPath("updateCarrierAssignmentPolicy"),
      locale,
      method: "PUT",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(request),
      parseData: adaptCarrierAssignmentPolicy,
      replayProtection: {
        kind: "idempotency-key",
        value: crypto.randomUUID(),
      },
    })
  ).data;
}

export async function runDeliveryAction(
  locale: ApiLocale,
  id: string,
  action: string,
  input?: string,
) {
  let operationId:
    | "assignDeliveryCourier"
    | "markDeliveryPickedUp"
    | "markDeliveryOutForDelivery"
    | "markDeliveryDelivered"
    | "markDeliveryFailed"
    | "updateDeliveryLocation";
  let body: Record<string, unknown> | undefined;
  switch (action) {
    case "ASSIGN":
      operationId = "assignDeliveryCourier";
      body = { courierId: input };
      break;
    case "PICKED_UP":
      operationId = "markDeliveryPickedUp";
      break;
    case "OUT_FOR_DELIVERY":
      operationId = "markDeliveryOutForDelivery";
      break;
    case "DELIVERED":
      operationId = "markDeliveryDelivered";
      break;
    case "FAILED":
      operationId = "markDeliveryFailed";
      body = { reason: input };
      break;
    case "UPDATE_LOCATION": {
      const [latitude, longitude] = (input ?? "")
        .split(",")
        .map((part) => part.trim());
      body = { latitude, longitude, recordedAt: new Date().toISOString() };
      operationId = "updateDeliveryLocation";
      break;
    }
    default:
      throw new TypeError("Unsupported server delivery action");
  }
  return dangerousApiMutation({
    operationKey: `delivery.${operationId}`,
    path: generatedOperationPath(operationId, { path: { id } }),
    locale,
    method: "POST",
    headers: { "Content-Type": "application/json" },
    ...(body === undefined ? {} : { body: JSON.stringify(body) }),
    parseData: adaptDeliveryDetail,
    replayProtection: {
      kind: "idempotency-key",
      value: crypto.randomUUID(),
    },
  });
}
