import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { OrderDetailPage } from "./OrderDetailPage";
import {
  adaptOrderDetail,
  orderDetailAccess,
  orderDetailPrivacyPolicy,
  orderDetailQueryKey,
} from "./model";

const orderId = "00000000-0000-4000-8000-000000000001";
const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;
const payload = {
  id: orderId,
  legalEntityId: "legal-id",
  brandId: "brand-id",
  outletId: "outlet-id",
  kitchenId: "kitchen-id",
  customerId: "customer-id",
  salesChannelId: "channel-id",
  orderType: "PICKUP",
  status: "PLACED",
  subtotal: "40.0000",
  discountTotal: "0.0000",
  deliveryFee: "0.0000",
  taxTotal: "6.0000",
  grandTotal: "46.0000",
  currency: "SAR",
  customerNote: "private customer note",
  placedAt: "2026-07-30T10:00:00Z",
  createdAt: "2026-07-30T09:59:00Z",
  items: [
    {
      id: "item-id",
      nameEn: "Burger",
      nameAr: "برجر",
      quantity: 2,
      unitPrice: "20.0000",
      totalPrice: "40.0000",
      status: "PENDING",
      modifiers: [
        {
          id: "modifier-id",
          nameEn: "Cheese",
          nameAr: "جبنة",
          priceDelta: "0.0000",
        },
      ],
    },
  ],
} as const;

describe("Order Detail", () => {
  it("adapts the management projection without persistence entities", () => {
    const order = adaptOrderDetail(payload);
    expect(order.grandTotal).toEqual({ amount: "46.0000", currency: "SAR" });
    expect(order.items[0]?.nameAr).toBe("برجر");
    expect(order.serverValidActions).toEqual([]);
  });

  it("rejects numeric backend money until the exact-string contract is fixed", () => {
    expect(() => adaptOrderDetail({ ...payload, grandTotal: 46 })).toThrow(
      "decimal string",
    );
  });

  it("rejects invalid item quantity and UTC values at the adapter edge", () => {
    expect(() =>
      adaptOrderDetail({
        ...payload,
        items: [{ ...payload.items[0], quantity: 0 }],
      }),
    ).toThrow("positive integer");
    expect(() =>
      adaptOrderDetail({ ...payload, placedAt: "2026-07-30 10:00" }),
    ).toThrow("UTC instant");
  });

  it("declares strict memory-only privacy handling", () => {
    expect(orderDetailPrivacyPolicy).toEqual({
      persistentCacheAllowed: false,
      payloadsAllowedInUrlsLogsAnalyticsOrScreenshots: false,
      customerNoteAllowedInTelemetry: false,
      clearOnLogoutPermissionOrScopeChange: true,
    });
  });

  it("keys the read by all scopes and the order id", () => {
    expect(orderDetailQueryKey(scope, orderId)).toEqual([
      "orders",
      "detail",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
      orderId,
    ]);
  });

  it("keeps route and transition permissions independent", () => {
    expect(
      orderDetailAccess(
        new Set(["orders.order.read", "orders.order.complete"]),
      ),
    ).toEqual({
      mayLoad: true,
      mayAccept: false,
      mayManage: false,
      mayComplete: true,
      mayCancel: false,
    });
  });

  it("renders equivalent English and Arabic detail", () => {
    const order = adaptOrderDetail(payload);
    const { rerender } = render(
      <OrderDetailPage
        locale="en"
        orderId={orderId}
        scope={scope}
        state={{ kind: "success", order }}
      />,
    );
    expect(screen.getByRole("heading", { name: "Order Detail" })).toBeVisible();
    expect(screen.getByText("Burger")).toBeVisible();
    expect(screen.getByText("SAR 46.0000")).toBeVisible();
    expect(screen.getByText(/13:00/u)).toBeVisible();
    expect(screen.getByText(orderId).tagName).toBe("BDI");
    expect(screen.queryByText("private customer note")).not.toBeInTheDocument();
    rerender(
      <OrderDetailPage
        locale="ar"
        orderId={orderId}
        scope={scope}
        state={{ kind: "success", order }}
      />,
    );
    expect(screen.getByRole("heading", { name: "تفاصيل الطلب" })).toBeVisible();
    expect(screen.getByText("برجر")).toBeVisible();
    expect(screen.getByText(/46.0000 ر.س/u)).toBeVisible();
  });

  it.each([
    ["loading", "Loading order"],
    ["empty", "Order is empty"],
    ["filtered-empty", "No matching order data"],
    ["permission-limited", "Order access is limited"],
    ["validation", "Order data is invalid"],
    ["conflict", "Order changed on the server"],
    ["rate-limited", "Too many requests"],
    ["integration-error", "Order could not be loaded"],
    ["offline", "You are offline"],
    ["disabled", "Order Detail is unavailable"],
    ["submitting", "Submitting order action"],
    ["not-found", "Order is unavailable"],
  ] as const)("renders the %s state safely", (kind, message) => {
    render(
      <OrderDetailPage
        locale="en"
        orderId={orderId}
        scope={scope}
        state={{ kind }}
      />,
    );
    expect(
      screen.getByText((content) => content.includes(message)),
    ).toBeVisible();
  });
});
