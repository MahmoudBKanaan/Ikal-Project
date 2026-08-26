import type { CurrentScope } from "@shared/scope/current-scope";
import {
  parseDecimalString,
  type DecimalString,
} from "@shared/api/adapters/money";
import { parseServerAllowedActions } from "@shared/actions/server-actions";
import { Permission } from "@shared/permissions/permission-catalogue";

export const deliveryActions = Object.freeze([
  "ASSIGN",
  "PICKED_UP",
  "OUT_FOR_DELIVERY",
  "DELIVERED",
  "FAILED",
  "UPDATE_LOCATION",
] as const);
export type DeliveryAction = (typeof deliveryActions)[number];

export const deliveryStatuses = Object.freeze([
  "UNASSIGNED",
  "ASSIGNED",
  "PICKED_UP",
  "OUT_FOR_DELIVERY",
  "DELIVERED",
  "FAILED",
] as const);
export type DeliveryStatus = (typeof deliveryStatuses)[number];

export const deliveryLifecycleActions = Object.freeze({
  UNASSIGNED: ["ASSIGN", "FAILED"],
  ASSIGNED: ["ASSIGN", "PICKED_UP", "FAILED"],
  PICKED_UP: ["OUT_FOR_DELIVERY", "UPDATE_LOCATION", "FAILED"],
  OUT_FOR_DELIVERY: ["DELIVERED", "UPDATE_LOCATION", "FAILED"],
  DELIVERED: [],
  FAILED: [],
} as const satisfies Record<DeliveryStatus, readonly DeliveryAction[]>);

export type AssignmentConflict = "CROSS_OUTLET" | "UNAVAILABLE" | null;

export const deliveryPermissionContract = Object.freeze({
  read: Permission.DeliveryRead,
  manage: Permission.DeliveryManage,
});
export const deliveryBoardPrivacyPolicy = Object.freeze({
  persist: false,
  urlFields: Object.freeze([
    "customer",
    "courier",
    "phone",
    "address",
    "coordinates",
    "route",
  ]),
  logPayloads: false,
  analyticsPayloads: false,
  fixturesContainPii: false,
});
export const deliveryBoardDisplayPolicy = Object.freeze({
  timeZone: "Asia/Riyadh",
  moneySource: "backend-exact-values",
  directionSource: "locale-and-backend-meta",
  bidiIsolation: true,
  liveTracking: "server-location-updates-only",
});

export interface DeliveryZoneViewModel {
  readonly id: string;
  readonly outletId: string;
  readonly code: string | null;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly geometryType: "RADIUS" | "POLYGON" | null;
  readonly centerLatitude: string | null;
  readonly centerLongitude: string | null;
  readonly radiusKm: string | null;
  readonly geoJson: string | null;
  readonly deliveryFee: DecimalString;
  readonly minimumOrder: DecimalString;
  readonly estimatedMinutes: number;
  readonly currency: string;
  readonly status: string;
}
export interface CourierViewModel {
  readonly id: string;
  readonly outletId: string;
  readonly code: string;
  readonly displayName: string;
  readonly status: string;
  readonly availability: string;
}
export interface DeliveryHistoryViewModel {
  readonly id: string;
  readonly fromStatus: string | null;
  readonly toStatus: string;
  readonly actorUserId: string | null;
  readonly reason: string | null;
  readonly changedAt: string;
}
export interface DeliveryViewModel {
  readonly id: string;
  readonly orderId: string;
  readonly orderNumber: string;
  readonly outletId: string;
  readonly zoneId: string | null;
  readonly courierId: string | null;
  readonly status: DeliveryStatus;
  readonly estimatedDeliveryAt: string | null;
  readonly latestLatitude: string | null;
  readonly latestLongitude: string | null;
  readonly latestLocationAt: string | null;
  readonly failureReason: string | null;
  readonly validActions: readonly DeliveryAction[];
}
export interface DeliveryDetailViewModel {
  readonly delivery: DeliveryViewModel;
  readonly history: readonly DeliveryHistoryViewModel[];
}
export interface CustomerTrackingProjection {
  readonly deliveryId: string;
  readonly deliveryStatus: DeliveryStatus;
  readonly latitude: string | null;
  readonly longitude: string | null;
  readonly recordedAt: string | null;
  readonly estimatedDeliveryAt: string | null;
}
export interface DeliveryBoardViewModel {
  readonly zones: readonly DeliveryZoneViewModel[];
  readonly couriers: readonly CourierViewModel[];
  readonly deliveries: readonly DeliveryViewModel[];
}

function record(value: unknown, label: string): Record<string, unknown> {
  if (typeof value !== "object" || value === null || Array.isArray(value))
    throw new TypeError(`${label} must be an object`);
  return value as Record<string, unknown>;
}
function text(value: unknown, label: string): string {
  if (typeof value !== "string" || value.trim() === "")
    throw new TypeError(`${label} must be text`);
  return value;
}
function nullableText(value: unknown, label: string): string | null {
  return value === null || value === undefined ? null : text(value, label);
}
function nullableDecimal(value: unknown): string | null {
  if (value === null || value === undefined) return null;
  if (typeof value === "number") return String(value);
  return nullableText(value, "decimal");
}
export function adaptDeliveryZone(value: unknown): DeliveryZoneViewModel {
  const v = record(value, "delivery zone");
  if (typeof v["estimatedMinutes"] !== "number")
    throw new TypeError("estimatedMinutes must be a number");
  const geometry =
    v["geometryType"] === "RADIUS" || v["geometryType"] === "POLYGON"
      ? v["geometryType"]
      : null;
  return Object.freeze({
    id: text(v["id"], "zone id"),
    outletId: text(v["outletId"], "zone outlet"),
    code: nullableText(v["code"], "zone code"),
    nameEn: text(v["nameEn"], "zone nameEn"),
    nameAr: text(v["nameAr"], "zone nameAr"),
    geometryType: geometry,
    centerLatitude: nullableDecimal(v["centerLatitude"]),
    centerLongitude: nullableDecimal(v["centerLongitude"]),
    radiusKm: nullableDecimal(v["radiusKm"]),
    geoJson: nullableText(v["geoJson"], "zone geoJson"),
    deliveryFee: parseDecimalString(v["deliveryFee"]),
    minimumOrder: parseDecimalString(v["minimumOrder"]),
    estimatedMinutes: v["estimatedMinutes"],
    currency: text(v["currency"], "zone currency"),
    status: text(v["status"], "zone status"),
  });
}
export function adaptCourier(value: unknown): CourierViewModel {
  const v = record(value, "courier");
  return Object.freeze({
    id: text(v["id"], "courier id"),
    outletId: text(v["outletId"], "courier outlet"),
    code: text(v["code"], "courier code"),
    displayName: text(v["displayName"], "courier name"),
    status: text(v["status"], "courier status"),
    availability: text(v["availability"], "courier availability"),
  });
}
export function adaptDelivery(value: unknown): DeliveryViewModel {
  const v = record(value, "delivery");
  const actions = parseServerAllowedActions(
    v["validActions"],
    deliveryActions,
    "delivery validActions",
  );
  const status = text(v["status"], "delivery status");
  if (!deliveryStatuses.includes(status as DeliveryStatus)) {
    throw new TypeError("delivery status is unknown");
  }
  return Object.freeze({
    id: text(v["id"], "delivery id"),
    orderId: text(v["orderId"], "delivery order id"),
    orderNumber: text(v["orderNumber"], "delivery order number"),
    outletId: text(v["outletId"], "delivery outlet"),
    zoneId: nullableText(v["zoneId"], "delivery zone"),
    courierId: nullableText(v["courierId"], "delivery courier"),
    status: status as DeliveryStatus,
    estimatedDeliveryAt: nullableText(
      v["estimatedDeliveryAt"],
      "delivery estimate",
    ),
    latestLatitude: nullableDecimal(v["latestLatitude"]),
    latestLongitude: nullableDecimal(v["latestLongitude"]),
    latestLocationAt: nullableText(
      v["latestLocationAt"],
      "delivery location time",
    ),
    failureReason: nullableText(v["failureReason"], "failure reason"),
    validActions: actions,
  });
}
export function adaptDeliveryDetail(value: unknown): DeliveryDetailViewModel {
  const v = record(value, "delivery detail");
  const nested = v["delivery"] === undefined ? v : v["delivery"];
  const historyValue = v["history"];
  const history = Array.isArray(historyValue)
    ? historyValue.map(adaptDeliveryHistory)
    : [];
  return Object.freeze({
    delivery: adaptDelivery(nested),
    history: Object.freeze(history),
  });
}
function adaptDeliveryHistory(value: unknown): DeliveryHistoryViewModel {
  const v = record(value, "delivery history");
  return Object.freeze({
    id: text(v["id"], "history id"),
    fromStatus: nullableText(v["fromStatus"], "from status"),
    toStatus: text(v["toStatus"], "to status"),
    actorUserId: nullableText(v["actorUserId"], "actor"),
    reason: nullableText(v["reason"], "history reason"),
    changedAt: text(v["changedAt"], "changedAt"),
  });
}
export function deliveryBoardQueryKey(scope: CurrentScope) {
  return [
    "delivery",
    "board",
    scope.company?.id ?? null,
    scope.outlet?.id ?? null,
  ] as const;
}
export function deliveryDetailQueryKey(
  scope: CurrentScope,
  deliveryId: string,
) {
  return [
    "delivery",
    "detail",
    scope.company?.id ?? null,
    scope.outlet?.id ?? null,
    deliveryId,
  ] as const;
}
export function mayAccessDeliveryBoard(
  permissions: ReadonlySet<string>,
): boolean {
  return (
    permissions.has(deliveryPermissionContract.read) ||
    permissions.has(deliveryPermissionContract.manage)
  );
}

export function assignmentConflict(
  courier: CourierViewModel,
  delivery: Pick<DeliveryViewModel, "outletId" | "courierId">,
): AssignmentConflict {
  if (courier.outletId !== delivery.outletId) return "CROSS_OUTLET";
  if (
    courier.status !== "ACTIVE" ||
    (courier.availability !== "AVAILABLE" && courier.id !== delivery.courierId)
  ) {
    return "UNAVAILABLE";
  }
  return null;
}

export function assignableCouriers(
  couriers: readonly CourierViewModel[],
  delivery: Pick<DeliveryViewModel, "outletId" | "courierId">,
): readonly CourierViewModel[] {
  return Object.freeze(
    couriers.filter(
      (courier) => assignmentConflict(courier, delivery) === null,
    ),
  );
}

export function zoneCoversCoordinate(
  zone: DeliveryZoneViewModel,
  latitude: number,
  longitude: number,
): boolean {
  if (zone.status !== "ACTIVE" || zone.geometryType === null) return false;
  if (zone.geometryType === "RADIUS") {
    if (
      zone.centerLatitude === null ||
      zone.centerLongitude === null ||
      zone.radiusKm === null
    ) {
      return false;
    }
    return (
      haversineKm(
        latitude,
        longitude,
        Number(zone.centerLatitude),
        Number(zone.centerLongitude),
      ) <= Number(zone.radiusKm)
    );
  }
  return pointInPolygon(longitude, latitude, zone.geoJson);
}

export function customerTrackingFromDelivery(
  delivery: DeliveryViewModel,
): CustomerTrackingProjection {
  return Object.freeze({
    deliveryId: delivery.id,
    deliveryStatus: delivery.status,
    latitude: delivery.latestLatitude,
    longitude: delivery.latestLongitude,
    recordedAt: delivery.latestLocationAt,
    estimatedDeliveryAt: delivery.estimatedDeliveryAt,
  });
}

function haversineKm(
  lat1: number,
  lon1: number,
  lat2: number,
  lon2: number,
): number {
  const toRad = (value: number) => (value * Math.PI) / 180;
  const dLat = toRad(lat2 - lat1);
  const dLon = toRad(lon2 - lon1);
  const a =
    Math.sin(dLat / 2) * Math.sin(dLat / 2) +
    Math.cos(toRad(lat1)) *
      Math.cos(toRad(lat2)) *
      Math.sin(dLon / 2) *
      Math.sin(dLon / 2);
  return 2 * 6371.0088 * Math.asin(Math.min(1, Math.sqrt(a)));
}

function pointInPolygon(
  longitude: number,
  latitude: number,
  geoJson: string | null,
): boolean {
  if (geoJson === null || geoJson.trim() === "") return false;
  const ring = parseCoordinatePairs(geoJson);
  if (ring.length < 4) return false;
  let inside = false;
  for (let i = 0, j = ring.length - 1; i < ring.length; j = i++) {
    const xi = ring[i]?.[0] ?? 0;
    const yi = ring[i]?.[1] ?? 0;
    const xj = ring[j]?.[0] ?? 0;
    const yj = ring[j]?.[1] ?? 0;
    const intersect =
      yi > latitude !== yj > latitude &&
      longitude < ((xj - xi) * (latitude - yi)) / (yj - yi) + xi;
    if (intersect) inside = !inside;
  }
  return inside;
}

function parseCoordinatePairs(geoJson: string): [number, number][] {
  const points: [number, number][] = [];
  let index = 0;
  while (index < geoJson.length) {
    const open = geoJson.indexOf("[", index);
    if (open < 0) break;
    const comma = geoJson.indexOf(",", open + 1);
    const close = geoJson.indexOf("]", open + 1);
    if (comma < 0 || close < 0 || comma > close) {
      index = open + 1;
      continue;
    }
    const x = Number(geoJson.slice(open + 1, comma).trim());
    const y = Number(geoJson.slice(comma + 1, close).trim());
    if (Number.isFinite(x) && Number.isFinite(y)) points.push([x, y]);
    index = close + 1;
  }
  return points;
}

export type DeliveryBoardState =
  | {
      readonly kind:
        | "loading"
        | "empty"
        | "permission-limited"
        | "validation"
        | "conflict"
        | "rate-limited"
        | "integration-error"
        | "offline"
        | "not-found"
        | "submitting";
    }
  | { readonly kind: "success"; readonly board: DeliveryBoardViewModel };
export type DeliveryDetailState =
  | {
      readonly kind:
        | "loading"
        | "empty"
        | "permission-limited"
        | "validation"
        | "conflict"
        | "rate-limited"
        | "integration-error"
        | "offline"
        | "submitting"
        | "not-found";
    }
  | { readonly kind: "success"; readonly detail: DeliveryDetailViewModel };
