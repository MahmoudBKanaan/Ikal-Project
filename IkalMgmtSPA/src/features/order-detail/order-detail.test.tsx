import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { HttpTransportError } from "@shared/api/client/transport-state";
import { OrderDetailPage } from "./OrderDetailPage";
import { Permission } from "@shared/permissions/permission-catalogue";
import { configureRouterNavigation } from "@routes/navigation";
import { parseUtcInstant } from "@shared/api/adapters/date-time";
import {
  adaptOrderDetail,
  adaptOrderPaymentAggregate,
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
  orderNumber: "IKL-2026-000001",
  legalEntityId: "legal-id",
  legalEntityNameEn: "Ikal Foods LLC",
  legalEntityNameAr: "شركة إكال للأغذية",
  brandId: "brand-id",
  brandNameEn: "Lugma",
  brandNameAr: "لقمة",
  outletId: "outlet-id",
  outletNameEn: "Riyadh outlet",
  outletNameAr: "فرع الرياض",
  kitchenId: "kitchen-id",
  kitchenNameEn: "Main kitchen",
  kitchenNameAr: "المطبخ الرئيسي",
  customerId: "customer-id",
  salesChannelId: "channel-id",
  salesChannelNameEn: "Lugma app",
  salesChannelNameAr: "تطبيق لقمة",
  orderType: "PICKUP",
  status: "PLACED",
  paymentMethod: "CASH",
  paymentStatus: "INITIATED",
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
      kitchenId: "kitchen-id",
      kitchenNameEn: "Main kitchen",
      kitchenNameAr: "المطبخ الرئيسي",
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
      specifications: [
        {
          id: "specification-snapshot-id",
          specificationNameEn: "Size",
          specificationNameAr: "الحجم",
          optionNameEn: "Big",
          optionNameAr: "كبير",
          priceDelta: "2.0000",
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
    expect(order.items[0]?.specifications[0]?.priceDelta).toEqual({
      amount: "2.0000",
      currency: "SAR",
    });
    expect(order.serverValidActions).toEqual([]);
    expect(order.paymentMethod).toBe("CASH");
    expect(order.paymentStatus).toBe("INITIATED");
  });

  it("rejects numeric backend money until the exact-string contract is fixed", () => {
    expect(() => adaptOrderDetail({ ...payload, grandTotal: 46 })).toThrow(
      "decimal string",
    );
  });

  it("accepts guest orders without a customer account", () => {
    const order = adaptOrderDetail({ ...payload, customerId: null });

    expect(order.customerId).toBeNull();
  });

  it("renders Mada as the selected order payment method", () => {
    render(
      <OrderDetailPage
        locale="en"
        orderId={orderId}
        scope={scope}
        state={{
          kind: "success",
          order: adaptOrderDetail({ ...payload, paymentMethod: "MADA" }),
        }}
      />,
    );

    expect(screen.getByText("Mada")).toBeVisible();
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

  it("adapts and renders server-computed payment reconciliation aggregates", () => {
    const aggregate = adaptOrderPaymentAggregate({
      orderAggregate: {
        attemptCount: 2,
        statusCounts: { CAPTURED: 1, FAILED: 1 },
        totalAttemptedAmount: "92.0000",
        capturedAmount: "46.0000",
        fullyRefundedAmount: "0.0000",
        currency: "SAR",
        latestPaymentId: "payment-id",
        latestStatus: "CAPTURED",
        reconciliationRequired: true,
      },
    });
    render(
      <OrderDetailPage
        locale="en"
        orderId={orderId}
        paymentAggregate={aggregate}
        scope={scope}
        state={{ kind: "success", order: adaptOrderDetail(payload) }}
      />,
    );
    expect(screen.getAllByText("Captured")).toHaveLength(2);
    expect(screen.getAllByText(/SAR\s46\.00/)).toHaveLength(2);
    expect(screen.getByText("Review required")).toBeVisible();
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
        new Set([Permission.OrdersOrderRead, Permission.OrdersOrderComplete]),
      ),
    ).toEqual({
      mayLoad: true,
      mayAccept: false,
      mayManage: false,
      mayComplete: true,
      mayCancel: false,
      mayRequestRefund: false,
      mayApproveRefund: false,
      mayVerifyPayment: false,
      mayAssignDelivery: false,
      mayReadAudit: false,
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
    expect(screen.getByText(/Size: Big — SAR\s2\.00/)).toBeVisible();
    expect(screen.getByText(/SAR\s46\.00/)).toBeVisible();
    expect(screen.getByText(/13:00/u)).toBeVisible();
    expect(screen.getByText("IKL-2026-000001").tagName).toBe("BDI");
    expect(screen.getByText("Ikal Foods LLC")).toBeVisible();
    expect(screen.getByText("Lugma")).toBeVisible();
    expect(screen.getByText("Riyadh outlet")).toBeVisible();
    expect(screen.getByText("Main kitchen")).toBeVisible();
    expect(screen.getByText("Lugma app")).toBeVisible();
    expect(screen.getByText("Cash")).toBeVisible();
    expect(screen.getByText("Initiated")).toBeVisible();
    expect(screen.queryByText("brand-id")).not.toBeInTheDocument();
    expect(screen.getByText("private customer note")).toBeVisible();
    expect(screen.getByText("cust…r-id")).toBeVisible();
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
    expect(screen.getByText("سياق التسعير")).toBeVisible();
    expect(screen.getByText("نقداً")).toBeVisible();
  });

  it("returns to the orders page through SPA navigation", async () => {
    const navigate = vi.fn();
    configureRouterNavigation(navigate);

    try {
      render(
        <OrderDetailPage
          locale="en"
          orderId={orderId}
          scope={scope}
          state={{ kind: "success", order: adaptOrderDetail(payload) }}
        />,
      );

      await userEvent.click(screen.getByRole("button", { name: "Return" }));
      expect(navigate).toHaveBeenCalledWith("/orders", undefined);
    } finally {
      configureRouterNavigation(null);
    }
  });

  it("shows only response-valid permitted actions and handles rejection", async () => {
    const rejected = vi.fn();
    const action = vi.fn().mockRejectedValue(new Error("409"));
    const confirm = vi
      .fn()
      .mockResolvedValue({ confirmed: true, reason: null });
    const order = adaptOrderDetail({
      ...payload,
      validActions: ["ACCEPT"],
    });
    render(
      <OrderDetailPage
        effectivePermissions={new Set([Permission.OrdersOrderAccept])}
        locale="en"
        onAction={action}
        onActionRejected={rejected}
        orderId={orderId}
        requestActionConfirmation={confirm}
        scope={scope}
        state={{ kind: "success", order }}
      />,
    );
    expect(
      screen.queryByRole("button", { name: "Mark collected" }),
    ).not.toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: "Cancel order" }),
    ).not.toBeInTheDocument();
    await userEvent.click(screen.getByRole("button", { name: "Accept order" }));
    expect(confirm).toHaveBeenCalledWith("ACCEPT");
    expect(action).toHaveBeenCalledWith("ACCEPT", null);
    expect(rejected).toHaveBeenCalledOnce();
  });

  it("reloads latest state on conflict and displays safe support IDs", async () => {
    const reload = vi.fn(() => Promise.resolve());
    const action = vi.fn().mockRejectedValue(
      new HttpTransportError({
        kind: "conflict",
        status: 409,
        retryAt: null,
        apiError: null,
        meta: null,
        supportIds: {
          requestId: "00000000-0000-4000-8000-000000000031",
          correlationId: "00000000-0000-4000-8000-000000000032",
        },
      }),
    );
    const order = adaptOrderDetail({
      ...payload,
      validActions: ["ACCEPT"],
    });
    render(
      <OrderDetailPage
        effectivePermissions={new Set([Permission.OrdersOrderAccept])}
        locale="en"
        onAction={action}
        orderId={orderId}
        reloadLatest={reload}
        requestActionConfirmation={() =>
          Promise.resolve({ confirmed: true, reason: null })
        }
        scope={scope}
        state={{ kind: "success", order }}
      />,
    );
    await userEvent.click(screen.getByRole("button", { name: "Accept order" }));
    expect(reload).toHaveBeenCalledOnce();
    expect(await screen.findByText(/retry explicitly/u)).toBeVisible();
    expect(
      screen.getByText("00000000-0000-4000-8000-000000000031").tagName,
    ).toBe("BDI");
    expect(
      screen.getByText("00000000-0000-4000-8000-000000000032").tagName,
    ).toBe("BDI");
    expect(action).toHaveBeenCalledOnce();
  });

  it("renders quote context, tax/discount snapshots, payment events, delivery and audit", () => {
    const order = adaptOrderDetail({
      ...payload,
      taxSnapshot: "6.0000",
      appliedOffers: [
        {
          offerId: "00000000-0000-4000-8000-000000000099",
          code: "WELCOME",
          titleEn: "Welcome",
          titleAr: "ترحيب",
          discountAmount: "0.0000",
          explanationEn: "Welcome offer",
          explanationAr: "عرض ترحيبي",
        },
      ],
      items: [
        {
          ...payload.items[0],
          taxSnapshot: "6.0000",
          discountSnapshot: "0.0000",
        },
      ],
    });
    render(
      <OrderDetailPage
        auditEvents={[
          {
            id: "00000000-0000-4000-8000-000000000021",
            action: "order.status.changed",
            createdAt: parseUtcInstant("2026-07-30T10:00:00Z"),
          },
        ]}
        delivery={{
          id: "00000000-0000-4000-8000-000000000022",
          status: "UNASSIGNED",
          courierId: null,
          zoneId: "00000000-0000-4000-8000-000000000023",
          estimatedDeliveryAt: null,
          validActions: ["ASSIGN"],
        }}
        locale="en"
        orderId={orderId}
        paymentEvents={[
          {
            id: "00000000-0000-4000-8000-000000000024",
            status: "CAPTURED",
            amount: { amount: "46.0000", currency: "SAR" } as never,
            provider: "local-simulator",
            createdAt: parseUtcInstant("2026-07-30T10:01:00Z"),
            validActions: ["REFUND"],
          },
        ]}
        scope={scope}
        state={{ kind: "success", order }}
      />,
    );
    expect(screen.getByText("Quote context")).toBeVisible();
    expect(screen.getByText("WELCOME")).toBeVisible();
    expect(screen.getByText(/Tax snapshot/)).toBeVisible();
    expect(screen.getByText("Captured")).toBeVisible();
    expect(screen.getByText("Unassigned")).toBeVisible();
    expect(screen.getByText("Order status changed")).toBeVisible();
  });

  it("keeps historical snapshots unchanged when compared after a later price change", () => {
    const first = adaptOrderDetail(payload);
    const second = adaptOrderDetail({
      ...payload,
      items: [
        {
          ...payload.items[0],
          unitPrice: "20.0000",
          totalPrice: "40.0000",
        },
      ],
    });
    expect(first.quote.grandTotal).toEqual(second.quote.grandTotal);
    expect(first.items[0]?.unitPrice).toEqual(second.items[0]?.unitPrice);
  });

  it("shows permission-separated refund, payment and delivery actions", async () => {
    const onApproveRefund = vi.fn().mockResolvedValue(undefined);
    const onRejectRefund = vi.fn().mockResolvedValue(undefined);
    const onVerifyPayment = vi.fn().mockResolvedValue(undefined);
    const onRetryPayment = vi.fn().mockResolvedValue(undefined);
    const onAssignDelivery = vi.fn().mockResolvedValue(undefined);
    const order = adaptOrderDetail({
      ...payload,
      status: "REFUND_REQUESTED",
      validActions: [],
    });
    render(
      <OrderDetailPage
        delivery={{
          id: "delivery-id",
          status: "PENDING",
          courierId: null,
          zoneId: "zone-id",
          estimatedDeliveryAt: null,
          validActions: ["ASSIGN"],
        }}
        effectivePermissions={
          new Set([
            Permission.OrdersRefundApprove,
            Permission.PaymentManage,
            Permission.DeliveryManage,
          ])
        }
        locale="en"
        onApproveRefund={onApproveRefund}
        onAssignDelivery={onAssignDelivery}
        onRejectRefund={onRejectRefund}
        onRetryPayment={onRetryPayment}
        onVerifyPayment={onVerifyPayment}
        orderId={orderId}
        paymentEvents={[
          {
            id: "pay-1",
            status: "FAILED",
            amount: { amount: "46.0000", currency: "SAR" } as never,
            provider: "local-simulator",
            createdAt: parseUtcInstant("2026-07-30T10:01:00Z"),
            validActions: ["VERIFY", "RETRY"],
          },
        ]}
        scope={scope}
        state={{ kind: "success", order }}
      />,
    );
    expect(
      screen.getByRole("button", { name: "Approve refund" }),
    ).toBeVisible();
    expect(screen.getByRole("button", { name: "Reject refund" })).toBeVisible();
    expect(
      screen.getByRole("button", { name: "Verify payment" }),
    ).toBeVisible();
    expect(screen.getByRole("button", { name: "Retry payment" })).toBeVisible();
    expect(
      screen.getByRole("button", { name: "Assign courier" }),
    ).toBeVisible();
    await userEvent.click(
      screen.getByRole("button", { name: "Reject refund" }),
    );
    expect(onRejectRefund).toHaveBeenCalledOnce();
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
