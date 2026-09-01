import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import { DeliveryBoardPage } from "./DeliveryBoardPage";
import { DeliveryDetailPage } from "./DeliveryDetailPage";
import { DeliveryZonesPage } from "./DeliveryZonesPage";
import {
  adaptCourier,
  adaptDelivery,
  adaptDeliveryDetail,
  adaptDeliveryZone,
  assignmentConflict,
  assignableCouriers,
  customerTrackingFromDelivery,
  deliveryBoardQueryKey,
  deliveryLifecycleActions,
  mayAccessDeliveryBoard,
  zoneCoversCoordinate,
} from "./model";

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: null,
  brand: null,
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: null,
} as const;

const zone = adaptDeliveryZone({
  id: "zone-1",
  outletId: "outlet",
  code: "ABHA",
  nameEn: "Abha centre",
  nameAr: "وسط أبها",
  geometryType: "RADIUS",
  centerLatitude: "18.216400",
  centerLongitude: "42.505300",
  radiusKm: "5",
  geoJson: null,
  deliveryFee: "8.0000",
  minimumOrder: "0.0000",
  estimatedMinutes: 30,
  currency: "SAR",
  status: "ACTIVE",
});
const courier = adaptCourier({
  id: "courier-1",
  outletId: "outlet",
  employeeId: null,
  userId: null,
  code: "C-1",
  displayName: "Synthetic Courier",
  whatsappNumber: "+966500000001",
  vehicleType: "MOTORCYCLE",
  vehicleRegistration: "ABC-1234",
  notes: null,
  autoAssignmentEnabled: true,
  assignmentPriority: 100,
  maxActiveDeliveries: 2,
  activeDeliveries: 0,
  eligibleZoneIds: ["zone-1"],
  lastAssignedAt: null,
  status: "ACTIVE",
  availability: "AVAILABLE",
  version: 0,
});
const replacementCourier = {
  ...courier,
  id: "courier-2",
  code: "C-2",
  displayName: "Replacement Courier",
};
const delivery = adaptDelivery({
  id: "delivery-1",
  orderId: "order-1",
  orderNumber: "ORD-1001",
  outletId: "outlet",
  zoneId: "zone-1",
  courierId: null,
  status: "UNASSIGNED",
  estimatedDeliveryAt: "2026-08-20T12:00:00Z",
  latestLatitude: null,
  latestLongitude: null,
  latestLocationAt: null,
  failureReason: null,
  validActions: ["ASSIGN", "FAILED"],
});

describe("IFM-19 delivery routes and contracts", () => {
  it("uses canonical permissions and outlet-bound query keys", () => {
    expect(mayAccessDeliveryBoard(new Set(["delivery.read"]))).toBe(true);
    expect(mayAccessDeliveryBoard(new Set(["delivery.manage"]))).toBe(true);
    expect(mayAccessDeliveryBoard(new Set(["delivery.admin"]))).toBe(false);
    expect(deliveryBoardQueryKey(scope)).toEqual([
      "delivery",
      "board",
      "company",
      "outlet",
    ]);
  });

  it("renders the board with dedicated zone and courier links", () => {
    render(
      <MemoryRouter>
        <DeliveryBoardPage
          canManage
          locale="en"
          scope={scope}
          state={{
            kind: "success",
            board: {
              deliveries: [delivery],
              zones: [zone],
              couriers: [courier],
            },
          }}
          onAction={() => Promise.resolve()}
        />
      </MemoryRouter>,
    );
    expect(screen.getByText("ORD-1001")).toBeVisible();
    expect(screen.getByRole("link", { name: "Zones" })).toHaveAttribute(
      "href",
      "/delivery/zones",
    );
    expect(
      screen.getByRole("link", { name: "Carrier management" }),
    ).toHaveAttribute("href", "/delivery/carriers");
    expect(
      screen.getByRole("button", { name: "Assign courier" }),
    ).toBeVisible();
    expect(screen.getByRole("article", { name: "ORD-1001" })).toHaveClass(
      "delivery-order-card",
    );
    expect(screen.getByLabelText("Order actions")).toContainElement(
      screen.getByRole("button", { name: "Assign courier" }),
    );
  });

  it("renders the assigned courier name instead of its identifier", () => {
    render(
      <MemoryRouter>
        <DeliveryBoardPage
          canManage
          locale="en"
          onAction={() => Promise.resolve()}
          scope={scope}
          state={{
            kind: "success",
            board: {
              deliveries: [
                {
                  ...delivery,
                  courierId: courier.id,
                  status: "ASSIGNED",
                  validActions: ["ASSIGN", "PICKED_UP", "FAILED"],
                },
              ],
              zones: [zone],
              couriers: [courier, replacementCourier],
            },
          }}
        />
      </MemoryRouter>,
    );

    expect(screen.getByText("Synthetic Courier")).toBeVisible();
    expect(screen.queryByText("courier-1")).not.toBeInTheDocument();
    expect(
      screen.getByRole("button", { name: "Reassign courier" }),
    ).toBeEnabled();
    expect(
      screen.getByRole("combobox", { name: "Reassign courier" }),
    ).toHaveValue(replacementCourier.id);
    expect(
      screen.queryByRole("option", { name: "Synthetic Courier" }),
    ).not.toBeInTheDocument();
    expect(
      screen.getByRole("option", { name: "Replacement Courier" }),
    ).toBeVisible();
  });

  it("blocks manual assignment when the delivery address is outside all zones", () => {
    render(
      <MemoryRouter>
        <DeliveryBoardPage
          canManage
          locale="en"
          onAction={() => Promise.resolve()}
          scope={scope}
          state={{
            kind: "success",
            board: {
              deliveries: [{ ...delivery, zoneId: null }],
              zones: [zone],
              couriers: [courier],
            },
          }}
        />
      </MemoryRouter>,
    );

    expect(
      screen.getByRole("option", { name: "Address outside delivery zones" }),
    ).toBeVisible();
    expect(
      screen.getByRole("button", { name: "Assign courier" }),
    ).toBeDisabled();
  });

  it("marks an eligible active delivery as delivered through the confirmed server action", async () => {
    const onAction = vi.fn(() => Promise.resolve());
    render(
      <MemoryRouter>
        <DeliveryBoardPage
          canManage
          locale="en"
          onAction={onAction}
          scope={scope}
          state={{
            kind: "success",
            board: {
              deliveries: [
                {
                  ...delivery,
                  courierId: courier.id,
                  status: "OUT_FOR_DELIVERY",
                  validActions: ["DELIVERED", "UPDATE_LOCATION", "FAILED"],
                },
              ],
              zones: [zone],
              couriers: [courier],
            },
          }}
        />
      </MemoryRouter>,
    );

    const deliveredButton = screen.getByRole("button", {
      name: "Mark as delivered",
    });
    expect(deliveredButton).toHaveClass("delivery-order-action--delivered");
    fireEvent.click(deliveredButton);

    expect(screen.getByRole("heading", { name: "Delivered" })).toBeVisible();
    fireEvent.click(screen.getByRole("button", { name: "Confirm" }));

    await waitFor(() => {
      expect(onAction).toHaveBeenCalledOnce();
    });
    expect(onAction).toHaveBeenCalledWith("delivery-1", "DELIVERED", undefined);
  });

  it("renders dedicated zone serviceability fields", () => {
    render(
      <MemoryRouter>
        <DeliveryZonesPage
          locale="en"
          state={{
            kind: "success",
            board: { deliveries: [], zones: [zone], couriers: [] },
          }}
        />
      </MemoryRouter>,
    );
    expect(screen.getByText("Abha centre")).toBeVisible();
    expect(screen.getAllByText("Radius").length).toBeGreaterThan(0);
    expect(screen.getByText("Active")).toBeVisible();
    expect(screen.getByRole("article", { name: "Abha centre" })).toHaveClass(
      "delivery-zone-card",
    );
  });

  it("reveals an unlabeled placeholder-led M3 zone form from the page header", () => {
    const onSave = vi.fn(() => Promise.resolve());
    const { container } = render(
      <MemoryRouter>
        <DeliveryZonesPage
          canManage
          locale="en"
          onSave={onSave}
          outletId="outlet"
          state={{
            kind: "success",
            board: { deliveries: [], zones: [zone], couriers: [] },
          }}
        />
      </MemoryRouter>,
    );

    const toggle = screen.getByRole("button", { name: "Create New Zone" });
    expect(toggle).toHaveAttribute("aria-expanded", "false");
    expect(screen.queryByRole("form")).not.toBeInTheDocument();

    fireEvent.click(toggle);

    expect(screen.getByRole("button", { name: "Close Form" })).toHaveAttribute(
      "aria-expanded",
      "true",
    );
    expect(screen.getByPlaceholderText("Zone code")).toBeVisible();
    expect(screen.getByPlaceholderText("English name")).toBeVisible();
    expect(screen.getByPlaceholderText("Arabic name")).toBeVisible();
    expect(
      container.querySelectorAll(".delivery-zone-create-card label"),
    ).toHaveLength(0);

    fireEvent.change(screen.getByPlaceholderText("Zone code"), {
      target: { value: "NORTH" },
    });
    fireEvent.change(screen.getByPlaceholderText("English name"), {
      target: { value: "North Abha" },
    });
    fireEvent.change(screen.getByPlaceholderText("Arabic name"), {
      target: { value: "شمال أبها" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Save Zone" }));

    expect(onSave).toHaveBeenCalledWith(
      expect.objectContaining({
        outletId: "outlet",
        code: "NORTH",
        nameEn: "North Abha",
        nameAr: "شمال أبها",
        geometryType: "RADIUS",
        deliveryFee: "0.0000",
        minimumOrder: "0.0000",
        estimatedMinutes: 20,
        status: "ACTIVE",
      }),
    );
  });

  it("edits an existing zone through its persistent backend identifier", () => {
    const onSave = vi.fn(() => Promise.resolve());
    render(
      <MemoryRouter>
        <DeliveryZonesPage
          canManage
          locale="en"
          onSave={onSave}
          outletId="outlet"
          state={{
            kind: "success",
            board: { deliveries: [], zones: [zone], couriers: [] },
          }}
        />
      </MemoryRouter>,
    );

    const toggle = screen.getByRole("button", { name: "Edit Zone" });
    expect(toggle).toHaveAttribute("aria-expanded", "false");
    fireEvent.click(toggle);

    expect(
      screen.getByRole("button", { name: "Close editor" }),
    ).toHaveAttribute("aria-expanded", "true");
    expect(screen.getByLabelText("English name")).toHaveValue("Abha centre");
    expect(screen.getByLabelText("Delivery fee")).toHaveValue("8.0000");

    fireEvent.change(screen.getByLabelText("English name"), {
      target: { value: "Greater Abha" },
    });
    fireEvent.change(screen.getByLabelText("Delivery fee"), {
      target: { value: "10.5000" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Save changes" }));

    expect(onSave).toHaveBeenCalledWith(
      expect.objectContaining({
        outletId: "outlet",
        code: "ABHA",
        nameEn: "Greater Abha",
        nameAr: "وسط أبها",
        geometryType: "RADIUS",
        centerLatitude: 18.2164,
        centerLongitude: 42.5053,
        radiusKm: 5,
        deliveryFee: "10.5000",
        minimumOrder: "0.0000",
        estimatedMinutes: 30,
        currency: "SAR",
        status: "ACTIVE",
      }),
      "zone-1",
    );
  });

  it("covers active radius serviceability and rejects inactive or distant points", () => {
    expect(zoneCoversCoordinate(zone, 18.22, 42.51)).toBe(true);
    expect(zoneCoversCoordinate(zone, 24.7136, 46.6753)).toBe(false);
    expect(
      zoneCoversCoordinate({ ...zone, status: "INACTIVE" }, 18.22, 42.51),
    ).toBe(false);
  });

  it("rejects assignment conflicts across outlets and busy couriers", () => {
    const busy = { ...courier, availability: "ASSIGNED" };
    const otherOutlet = { ...courier, outletId: "other-outlet" };
    const wrongZone = { ...courier, eligibleZoneIds: ["zone-2"] };
    const outsideEveryZone = { ...delivery, zoneId: null };
    expect(assignmentConflict(courier, delivery)).toBeNull();
    expect(assignmentConflict(busy, delivery)).toBe("UNAVAILABLE");
    expect(assignmentConflict(otherOutlet, delivery)).toBe("CROSS_OUTLET");
    expect(assignmentConflict(wrongZone, delivery)).toBe(
      "OUTSIDE_SERVICE_AREA",
    );
    expect(assignmentConflict(courier, outsideEveryZone)).toBe(
      "OUTSIDE_SERVICE_AREA",
    );
    expect(
      assignableCouriers([courier, busy, otherOutlet, wrongZone], delivery),
    ).toEqual([courier]);
  });

  it("exposes every server-owned lifecycle transition", () => {
    expect(deliveryLifecycleActions.UNASSIGNED).toEqual(["ASSIGN", "FAILED"]);
    expect(deliveryLifecycleActions.ASSIGNED).toEqual([
      "ASSIGN",
      "PICKED_UP",
      "FAILED",
    ]);
    expect(deliveryLifecycleActions.PICKED_UP).toEqual([
      "ASSIGN",
      "OUT_FOR_DELIVERY",
      "UPDATE_LOCATION",
      "FAILED",
    ]);
    expect(deliveryLifecycleActions.OUT_FOR_DELIVERY).toEqual([
      "ASSIGN",
      "DELIVERED",
      "UPDATE_LOCATION",
      "FAILED",
    ]);
    expect(deliveryLifecycleActions.DELIVERED).toEqual([]);
    expect(deliveryLifecycleActions.FAILED).toEqual([]);
  });

  it("propagates accepted courier location to customer tracking", () => {
    const moving = adaptDeliveryDetail({
      delivery: {
        ...delivery,
        status: "OUT_FOR_DELIVERY",
        courierId: "courier-1",
        latestLatitude: "18.216400",
        latestLongitude: "42.505300",
        latestLocationAt: "2026-08-20T12:15:00Z",
        validActions: ["DELIVERED", "UPDATE_LOCATION", "FAILED"],
      },
      history: [
        {
          id: "h1",
          fromStatus: "PICKED_UP",
          toStatus: "OUT_FOR_DELIVERY",
          actorUserId: "actor",
          reason: null,
          changedAt: "2026-08-20T12:02:00Z",
        },
      ],
    });
    expect(customerTrackingFromDelivery(moving.delivery)).toEqual({
      deliveryId: "delivery-1",
      deliveryStatus: "OUT_FOR_DELIVERY",
      latitude: "18.216400",
      longitude: "42.505300",
      recordedAt: "2026-08-20T12:15:00Z",
      estimatedDeliveryAt: "2026-08-20T12:00:00Z",
    });
    render(
      <MemoryRouter>
        <DeliveryDetailPage
          locale="en"
          state={{ kind: "success", detail: moving }}
        />
      </MemoryRouter>,
    );
    expect(screen.getByText("18.216400, 42.505300")).toBeVisible();
    expect(screen.getByText("PICKED_UP → OUT_FOR_DELIVERY")).toBeVisible();
  });

  it("fails closed when server data is malformed", () => {
    expect(() =>
      adaptDelivery({ id: "delivery-1", validActions: "ASSIGN" }),
    ).toThrow(TypeError);
  });

  it("supports explicit recovery and does not disguise an empty result as loading", () => {
    const retry = vi.fn();
    const { rerender } = render(
      <MemoryRouter>
        <DeliveryBoardPage
          locale="en"
          onRetry={retry}
          scope={scope}
          state={{ kind: "integration-error" }}
        />
      </MemoryRouter>,
    );
    fireEvent.click(screen.getByRole("button", { name: "Try again" }));
    expect(retry).toHaveBeenCalledOnce();

    rerender(
      <MemoryRouter>
        <DeliveryZonesPage locale="en" state={{ kind: "empty" }} />
      </MemoryRouter>,
    );
    expect(screen.getByText("No delivery zones")).toBeVisible();
    expect(screen.queryByText("Loading zones")).not.toBeInTheDocument();
  });
});
