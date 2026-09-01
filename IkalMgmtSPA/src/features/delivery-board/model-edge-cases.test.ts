import { describe, expect, it } from "vitest";
import {
  adaptCarrierAssignmentPolicy,
  adaptCourier,
  adaptDelivery,
  adaptDeliveryDetail,
  adaptDeliveryZone,
  assignmentConflict,
  deliveryDetailQueryKey,
  zoneCoversCoordinate,
} from "./model";

const baseZone = {
  id: "zone-1",
  outletId: "outlet-1",
  code: null,
  nameEn: "Zone",
  nameAr: "منطقة",
  geometryType: "RADIUS",
  centerLatitude: "18.2164",
  centerLongitude: "42.5053",
  radiusKm: "5",
  geoJson: null,
  deliveryFee: "8.0000",
  minimumOrder: "0.0000",
  estimatedMinutes: 30,
  currency: "SAR",
  status: "ACTIVE",
};

const baseCourier = {
  id: "courier-1",
  outletId: "outlet-1",
  employeeId: null,
  userId: null,
  code: "C-1",
  displayName: "Courier",
  whatsappNumber: "+966500000001",
  vehicleType: "MOTORCYCLE",
  vehicleRegistration: null,
  notes: null,
  autoAssignmentEnabled: true,
  assignmentPriority: 10,
  maxActiveDeliveries: 2,
  activeDeliveries: 0,
  eligibleZoneIds: [],
  lastAssignedAt: null,
  status: "ACTIVE",
  availability: "AVAILABLE",
  version: 0,
};

const baseDelivery = {
  id: "delivery-1",
  orderId: "order-1",
  orderNumber: "ORD-1",
  outletId: "outlet-1",
  zoneId: "zone-1",
  courierId: null,
  status: "UNASSIGNED",
  estimatedDeliveryAt: null,
  latestLatitude: null,
  latestLongitude: null,
  latestLocationAt: null,
  failureReason: null,
  validActions: ["ASSIGN"],
};

describe("delivery model edge cases", () => {
  it("adapts both assignment strategies and rejects malformed policies", () => {
    expect(
      adaptCarrierAssignmentPolicy({
        outletId: "outlet-1",
        autoAssignmentEnabled: true,
        selectionStrategy: "LEAST_ACTIVE_THEN_PRIORITY",
        whatsappEnabled: false,
        messageLocale: "en",
        version: 1,
      }),
    ).toMatchObject({ messageLocale: "en", version: 1 });
    expect(
      adaptCarrierAssignmentPolicy({
        outletId: "outlet-1",
        autoAssignmentEnabled: false,
        selectionStrategy: "PRIORITY_THEN_LEAST_ACTIVE",
        whatsappEnabled: true,
        messageLocale: "ar",
        version: 2,
      }),
    ).toMatchObject({ messageLocale: "ar", version: 2 });
    expect(() =>
      adaptCarrierAssignmentPolicy({
        outletId: "outlet-1",
        autoAssignmentEnabled: true,
        selectionStrategy: "RANDOM",
        whatsappEnabled: true,
        messageLocale: "en",
        version: 1,
      }),
    ).toThrow(/strategy/);
    expect(() =>
      adaptCarrierAssignmentPolicy({
        outletId: "outlet-1",
        autoAssignmentEnabled: true,
        selectionStrategy: "LEAST_ACTIVE_THEN_PRIORITY",
        whatsappEnabled: true,
        messageLocale: "fr",
        version: 1,
      }),
    ).toThrow(/locale/);
  });

  it("covers polygon, missing geometry, and radius serviceability", () => {
    const polygon = adaptDeliveryZone({
      ...baseZone,
      geometryType: "POLYGON",
      centerLatitude: null,
      centerLongitude: null,
      radiusKm: null,
      geoJson: "[[42,18],[43,18],[43,19],[42,19],[42,18]]",
    });
    expect(zoneCoversCoordinate(polygon, 18.5, 42.5)).toBe(true);
    expect(zoneCoversCoordinate(polygon, 20, 45)).toBe(false);
    expect(
      zoneCoversCoordinate(
        { ...polygon, geoJson: "[[42,18],[bad,19]]" },
        18.5,
        42.5,
      ),
    ).toBe(false);
    expect(
      zoneCoversCoordinate({ ...polygon, geoJson: "[[42,18" }, 18.5, 42.5),
    ).toBe(false);
    expect(zoneCoversCoordinate({ ...polygon, geoJson: "" }, 18.5, 42.5)).toBe(
      false,
    );
    const radius = adaptDeliveryZone(baseZone);
    expect(
      zoneCoversCoordinate({ ...radius, centerLatitude: null }, 18.2, 42.5),
    ).toBe(false);
    expect(
      zoneCoversCoordinate({ ...radius, centerLongitude: null }, 18.2, 42.5),
    ).toBe(false);
    expect(
      zoneCoversCoordinate({ ...radius, radiusKm: null }, 18.2, 42.5),
    ).toBe(false);
  });

  it("adapts flat and nested delivery detail shapes", () => {
    expect(adaptDeliveryDetail(baseDelivery).delivery.id).toBe("delivery-1");
    expect(
      adaptDeliveryDetail({
        delivery: baseDelivery,
        history: [
          {
            id: "history-1",
            fromStatus: null,
            toStatus: "UNASSIGNED",
            actorUserId: null,
            reason: null,
            changedAt: "2026-08-01T00:00:00Z",
          },
        ],
      }).history,
    ).toHaveLength(1);
    expect(
      deliveryDetailQueryKey(
        {
          company: null,
          legalEntity: null,
          brand: null,
          outlet: null,
          kitchen: null,
        },
        "delivery-1",
      ),
    ).toEqual(["delivery", "detail", null, null, "delivery-1"]);
  });

  it("rejects malformed zone, courier, and delivery projections", () => {
    const invalidZones = [
      null,
      { ...baseZone, estimatedMinutes: "30" },
      { ...baseZone, deliveryFee: 8 },
      { ...baseZone, code: 3 },
    ];
    for (const value of invalidZones)
      expect(() => adaptDeliveryZone(value)).toThrow();

    const invalidCouriers = [
      null,
      { ...baseCourier, vehicleType: "PLANE" },
      { ...baseCourier, eligibleZoneIds: {} },
      { ...baseCourier, eligibleZoneIds: [1] },
      { ...baseCourier, autoAssignmentEnabled: "yes" },
      { ...baseCourier, assignmentPriority: 1.5 },
    ];
    for (const value of invalidCouriers)
      expect(() => adaptCourier(value)).toThrow();

    expect(() =>
      adaptDelivery({ ...baseDelivery, status: "UNKNOWN" }),
    ).toThrow();
    expect(() =>
      adaptDelivery({ ...baseDelivery, validActions: ["UNKNOWN"] }),
    ).toThrow();
  });

  it("allows a busy courier to retain its existing assignment", () => {
    const courier = adaptCourier({ ...baseCourier, availability: "ASSIGNED" });
    const delivery = adaptDelivery({ ...baseDelivery, courierId: courier.id });
    expect(assignmentConflict(courier, delivery)).toBeNull();
    expect(
      assignmentConflict({ ...courier, status: "INACTIVE" }, delivery),
    ).toBe("UNAVAILABLE");
  });
});
