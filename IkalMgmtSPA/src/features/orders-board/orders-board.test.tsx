import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { parseUtcInstant } from "@shared/api/adapters/date-time";
import { OrdersBoardPage } from "./OrdersBoardPage";
import { Permission } from "@shared/permissions/permission-catalogue";
import { configureRouterNavigation } from "@routes/navigation";
import {
  adaptKitchenList,
  adaptOutletList,
} from "@features/branch-selector/model";
import {
  adaptOrderBoardItems,
  adaptOrdersBoardPage,
  approvedNewOrderCues,
  assertCurrentOrderVersion,
  defaultOrdersBoardFilters,
  newOrderCuePolicy,
  OrderActionSubmissionGuard,
  ordersBoardAccess,
  ordersBoardPermissions,
  ordersBoardPrivacyPolicy,
  ordersBoardPollingInterval,
  ordersBoardFiltersForRiyadhDay,
  ordersBoardQueryKey,
  ordersBoardSearchParams,
  orderStatuses,
  orderTypes,
  type OrdersBoardFilters,
  visibleOrderActions,
} from "./model";

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;
const payload = [
  {
    id: "00000000-0000-4000-8000-000000000001",
    orderNumber: "IKL-2026-000001",
    legalEntityId: "00000000-0000-4000-8000-000000000002",
    brandId: "00000000-0000-4000-8000-000000000003",
    brandNameEn: "Lugma",
    brandNameAr: "لقمة",
    outletId: "00000000-0000-4000-8000-000000000004",
    outletNameEn: "Riyadh outlet",
    outletNameAr: "فرع الرياض",
    kitchenId: "00000000-0000-4000-8000-000000000005",
    kitchenNameEn: "Main kitchen",
    kitchenNameAr: "المطبخ الرئيسي",
    salesChannelId: "00000000-0000-4000-8000-000000000006",
    salesChannelNameEn: "Lugma app",
    salesChannelNameAr: "تطبيق لقمة",
    orderType: "PICKUP",
    status: "PLACED",
    paymentMethod: "CASH",
    paymentStatus: "CAPTURED",
    grandTotal: "42.5000",
    currency: "SAR",
    placedAt: "2026-07-30T10:00:00Z",
    createdAt: "2026-07-30T09:59:00Z",
    version: 4,
  },
] as const;
const outletOptions = adaptOutletList([
  {
    id: "outlet-2",
    ikalCompanyId: "company",
    legalEntityId: "legal",
    legalEntityNameAr: "الكيان",
    legalEntityNameEn: "Legal entity",
    brandId: "brand",
    brandNameAr: "العلامة",
    brandNameEn: "Brand",
    nameAr: "فرع الرياض",
    nameEn: "Riyadh outlet",
    outletType: "PHYSICAL_BRANCH",
    city: "Riyadh",
    status: "ACTIVE",
    weeklyHours: [],
  },
]);
const kitchenOptions = adaptKitchenList([
  {
    id: "kitchen-2",
    ikalCompanyId: "company",
    outletId: "outlet-2",
    brandId: "brand",
    brandNameAr: "العلامة",
    brandNameEn: "Brand",
    nameAr: "مطبخ الرياض",
    nameEn: "Riyadh kitchen",
    kitchenType: "MAIN",
    city: "Riyadh",
    capacityLevel: null,
    status: "ACTIVE",
  },
]);

describe("Orders Board verified projection", () => {
  it("adapts safe DTO fields with exact money and UTC instants", () => {
    const orders = adaptOrderBoardItems(payload);
    expect(orders[0]?.grandTotal).toEqual({
      amount: "42.5000",
      currency: "SAR",
    });
    expect(orders[0]?.paymentMethod).toBe("CASH");
    expect(orders[0]?.paymentStatus).toBe("CAPTURED");
    expect(orders[0]?.urgentException).toBeNull();
    expect(orders[0]?.displayOrderNumber).toBe("IKL-2026-000001");
    expect(orders[0]?.optimisticVersion).toBe(4);
  });

  it("adapts numeric totals emitted by the generated API contract", () => {
    expect(
      adaptOrderBoardItems([{ ...payload[0], grandTotal: 42.5 }])[0]
        ?.grandTotal,
    ).toEqual({ amount: "42.5", currency: "SAR" });
  });

  it("accepts every canonical order status and fulfillment type", () => {
    for (const status of orderStatuses) {
      for (const orderType of orderTypes) {
        expect(
          adaptOrderBoardItems([{ ...payload[0], orderType, status }])[0],
        ).toMatchObject({ orderType, status });
      }
    }
  });

  it("separates every backend transition permission", () => {
    expect(ordersBoardPermissions).toEqual({
      read: Permission.OrdersOrderRead,
      accept: Permission.OrdersOrderAccept,
      manage: Permission.OrdersOrderManage,
      complete: Permission.OrdersOrderComplete,
      cancel: Permission.OrdersOrderCancel,
    });
    expect(ordersBoardAccess(new Set([Permission.OrdersOrderRead]))).toEqual({
      mayLoad: true,
      mayAccept: false,
      mayManageKitchen: false,
      mayComplete: false,
      mayCancel: false,
    });
  });

  it("keys reads by all five scopes", () => {
    expect(ordersBoardQueryKey(scope)).toEqual([
      "orders",
      "board",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
      "OPERATIONAL",
      null,
      null,
      null,
      null,
      null,
      null,
      0,
      20,
    ]);
  });

  it("defaults the runtime filter to the current Riyadh calendar day", () => {
    expect(
      ordersBoardFiltersForRiyadhDay(new Date("2026-08-25T12:30:00.000Z")),
    ).toMatchObject({
      status: "OPERATIONAL",
      placedFrom: parseUtcInstant("2026-08-24T21:00:00.000Z"),
      placedTo: parseUtcInstant("2026-08-25T20:59:59.999Z"),
      page: 0,
    });
  });

  it("maps the default Operational status to the server-backed status group", () => {
    expect(
      Object.fromEntries(
        ordersBoardSearchParams(scope, defaultOrdersBoardFilters),
      ),
    ).toMatchObject({ operational: "true", page: "0", size: "20" });
  });

  it("adapts bounded zero-based server pages", () => {
    expect(
      adaptOrdersBoardPage({
        content: payload,
        page: 0,
        size: 20,
        totalElements: 21,
        totalPages: 2,
      }),
    ).toMatchObject({ page: 0, size: 20, totalElements: 21, totalPages: 2 });
    expect(() =>
      adaptOrdersBoardPage({
        content: [],
        page: 0,
        size: 101,
        totalElements: 0,
        totalPages: 0,
      }),
    ).toThrow("between 1 and 100");
  });

  it("maps only supported scope/date/status filters to backend parameters", () => {
    const params = ordersBoardSearchParams(scope, {
      ...defaultOrdersBoardFilters,
      status: "PLACED",
      outletId: "outlet-filter",
      kitchenId: "kitchen-filter",
      salesChannelId: "channel-filter",
      orderType: "PICKUP",
      placedFrom: parseUtcInstant("2026-07-29T21:00:00Z"),
      placedTo: parseUtcInstant("2026-07-30T20:59:59Z"),
      page: 2,
      size: 50,
    });
    expect(Object.fromEntries(params)).toEqual({
      legalEntityId: "legal",
      brandId: "brand",
      outletId: "outlet-filter",
      kitchenId: "kitchen-filter",
      salesChannelId: "channel-filter",
      status: "PLACED",
      orderType: "PICKUP",
      placedFrom: "2026-07-29T21:00:00Z",
      placedTo: "2026-07-30T20:59:59Z",
      page: "2",
      size: "50",
    });
    expect(params.has("companyId")).toBe(false);
    expect(() =>
      ordersBoardSearchParams(scope, {
        ...defaultOrdersBoardFilters,
        size: 101,
      }),
    ).toThrow("between 1 and 100");
  });

  it("declares non-persistent sensitive-data handling", () => {
    expect(ordersBoardPrivacyPolicy).toEqual({
      persistentCacheAllowed: false,
      orderPayloadsAllowedInUrlsLogsOrAnalytics: false,
      signedUrlsAllowed: false,
      clearOnLogoutOrScopeChange: true,
    });
  });

  it("polls only while the page is visible", () => {
    expect(ordersBoardPollingInterval(true, "visible")).toBe(15_000);
    expect(ordersBoardPollingInterval(true, "hidden")).toBeNull();
    expect(ordersBoardPollingInterval(false, "visible")).toBeNull();
  });

  it("intersects server-valid actions with effective permissions", () => {
    expect(
      visibleOrderActions(
        ["ACCEPT", "CANCEL"],
        new Set([Permission.OrdersOrderAccept]),
      ),
    ).toEqual([]);
    expect(
      visibleOrderActions(
        ["ACCEPT", "CANCEL"],
        new Set([Permission.OrdersOrderAccept, Permission.OrdersOrderManage]),
      ),
    ).toEqual(["ACCEPT"]);
    expect(() =>
      adaptOrderBoardItems([{ ...payload[0], validActions: ["UNKNOWN"] }]),
    ).toThrow("unknown action");
  });

  it("blocks duplicate action submissions until the first finishes", () => {
    const guard = new OrderActionSubmissionGuard();
    expect(guard.begin(payload[0].id, "ACCEPT")).toBe(true);
    expect(guard.begin(payload[0].id, "ACCEPT")).toBe(false);
    expect(guard.begin(payload[0].id, "CANCEL")).toBe(false);
    expect(guard.isSubmitting(payload[0].id, "ACCEPT")).toBe(true);
    guard.finish(payload[0].id, "ACCEPT");
    expect(guard.begin(payload[0].id, "ACCEPT")).toBe(true);
  });

  it("rejects stale board versions before an order transition", () => {
    expect(() => {
      assertCurrentOrderVersion(4, 5);
    }).toThrow("VERSION_CONFLICT");
    expect(() => {
      assertCurrentOrderVersion(5, 5);
    }).not.toThrow();
  });

  it("keeps new-order cues disabled until both approvals exist", () => {
    expect(newOrderCuePolicy).toMatchObject({
      accessibilityApproved: false,
      operationsApproved: false,
      audibleEnabled: false,
      visualEnabled: false,
    });
    expect(
      approvedNewOrderCues({
        accessibilityApproved: true,
        operationsApproved: false,
      }),
    ).toEqual({ audibleEnabled: false, visualEnabled: false });
    expect(
      approvedNewOrderCues({
        accessibilityApproved: true,
        operationsApproved: true,
      }),
    ).toEqual({ audibleEnabled: true, visualEnabled: true });
  });

  it("renders bilingual bidi-safe cards with Riyadh time and server money", () => {
    const page = adaptOrdersBoardPage({
      content: payload,
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
    });
    const { rerender } = render(
      <OrdersBoardPage
        locale="en"
        now={new Date("2026-07-30T10:05:00Z")}
        scope={scope}
        state={{ kind: "success", page }}
      />,
    );
    expect(screen.getByRole("heading", { name: "Orders Board" })).toBeVisible();
    expect(screen.getByText(/SAR\s*42\.50/u)).toBeVisible();
    expect(screen.getByText(/13:00/u)).toBeVisible();
    expect(screen.getByText("5 min elapsed")).toBeVisible();
    expect(screen.getByText("IKL-2026-000001")).toBeVisible();
    expect(screen.getByText("Lugma")).toBeVisible();
    expect(screen.getByText("Riyadh outlet")).toBeVisible();
    expect(screen.getByText("Main kitchen")).toBeVisible();
    expect(screen.getByText("Lugma app")).toBeVisible();
    expect(
      screen.queryByText(payload[0].salesChannelId),
    ).not.toBeInTheDocument();
    expect(screen.getByText("Version: 4")).toBeVisible();
    expect(screen.getByText("Payment: CASH · CAPTURED")).toBeVisible();
    expect(screen.getByText("Exceptions: unavailable")).toBeVisible();
    expect(screen.getByText(payload[0].orderNumber).tagName).toBe("BDI");
    rerender(
      <OrdersBoardPage
        locale="ar"
        now={new Date("2026-07-30T10:05:00Z")}
        scope={scope}
        state={{ kind: "success", page }}
      />,
    );
    expect(screen.getByRole("heading", { name: "لوحة الطلبات" })).toBeVisible();
    expect(screen.getByText(/٤٢٫٥٠.*ر\.س/u)).toBeVisible();
  });

  it("renders Operational orders in one group while preserving each card status", () => {
    const page = adaptOrdersBoardPage({
      content: [
        payload[0],
        {
          ...payload[0],
          id: "00000000-0000-4000-8000-000000000099",
          orderNumber: "IKL-2026-000099",
          displayOrderNumber: "IKL-2026-000099",
          status: "READY",
          validActions: [],
        },
      ],
      page: 0,
      size: 20,
      totalElements: 2,
      totalPages: 1,
    });

    render(
      <OrdersBoardPage
        locale="en"
        now={new Date("2026-07-30T10:05:00Z")}
        scope={scope}
        state={{ kind: "success", page }}
      />,
    );

    expect(screen.getByRole("heading", { name: "Operational" })).toBeVisible();
    expect(
      screen.queryByRole("heading", { name: "PLACED" }),
    ).not.toBeInTheDocument();
    expect(
      screen.queryByRole("heading", { name: "READY" }),
    ).not.toBeInTheDocument();
    expect(
      Array.from(document.querySelectorAll(".order-status-chip")).map(
        (chip) => chip.textContent,
      ),
    ).toEqual(["PLACED", "READY"]);
  });

  it("hides an active preparation card and restores its completion action when due", () => {
    const page = adaptOrdersBoardPage({
      content: [
        {
          ...payload[0],
          status: "PREPARING",
          preparationStartedAt: "2026-07-30T10:00:00Z",
          preparationDueAt: "2026-07-30T10:10:00Z",
          preparationDurationMinutes: 10,
          validActions: ["MARK_READY"],
        },
      ],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
    });
    const { rerender } = render(
      <OrdersBoardPage
        locale="en"
        now={new Date("2026-07-30T10:05:00Z")}
        scope={scope}
        state={{ kind: "success", page }}
        effectivePermissions={new Set([Permission.OrdersOrderManage])}
      />,
    );
    expect(screen.queryByText("IKL-2026-000001")).toBeNull();
    expect(screen.getByText(/1 order\(s\) preparing/u)).toHaveTextContent(
      "05:00 remaining",
    );

    rerender(
      <OrdersBoardPage
        locale="en"
        now={new Date("2026-07-30T10:10:00Z")}
        scope={scope}
        state={{ kind: "success", page }}
        effectivePermissions={new Set([Permission.OrdersOrderManage])}
      />,
    );
    expect(screen.getByText("IKL-2026-000001")).toBeVisible();
    expect(
      screen.getByRole("button", { name: "Confirm order completion" }),
    ).toBeEnabled();
  });

  it.each([
    ["loading", "Loading orders"],
    ["empty", "No orders found"],
    ["filtered-empty", "No orders match the filters"],
    ["permission-limited", "Order access is limited"],
    ["validation", "Filters could not be applied"],
    ["conflict", "Order changed on the server"],
    ["rate-limited", "Too many requests"],
    ["integration-error", "Orders could not be loaded"],
    ["offline", "You are offline"],
    ["disabled", "Orders Board is unavailable"],
    ["submitting", "Submitting order action"],
  ] as const)("renders the %s state", (kind, message) => {
    render(<OrdersBoardPage locale="en" scope={scope} state={{ kind }} />);
    expect(
      screen.getByText((content) => content.includes(message)),
    ).toBeVisible();
  });

  it("resets pagination when a server-backed status tab changes", async () => {
    const changes: unknown[] = [];
    const page = adaptOrdersBoardPage({
      content: [],
      page: 2,
      size: 20,
      totalElements: 0,
      totalPages: 3,
    });
    render(
      <OrdersBoardPage
        filters={{ ...defaultOrdersBoardFilters, page: 2 }}
        locale="en"
        onFiltersChange={(filters) => changes.push(filters)}
        scope={scope}
        state={{ kind: "success", page }}
      />,
    );
    expect(screen.getByRole("group", { name: "Order filters" })).toHaveClass(
      "orders-filter-bar",
    );
    await userEvent.selectOptions(
      screen.getByRole("combobox", { name: "Status" }),
      "PLACED",
    );
    expect(changes).toContainEqual({
      ...defaultOrdersBoardFilters,
      page: 0,
      status: "PLACED",
    });
  });

  it("localizes operational values without changing server filter values", async () => {
    const changes: OrdersBoardFilters[] = [];
    const page = adaptOrdersBoardPage({
      content: payload,
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
    });

    render(
      <OrdersBoardPage
        locale="ar"
        onFiltersChange={(filters) => changes.push(filters)}
        scope={scope}
        state={{ kind: "success", page }}
      />,
    );

    expect(screen.getByRole("option", { name: "قيد التحضير" })).toHaveValue(
      "PREPARING",
    );
    expect(screen.getAllByText("تم تقديمه")).not.toHaveLength(0);
    expect(screen.getAllByText("استلام من الفرع")).not.toHaveLength(0);
    expect(screen.getByText(/الدفع: نقداً · مُحصّل/u)).toBeVisible();

    await userEvent.selectOptions(
      screen.getByRole("combobox", { name: "الحالة" }),
      "PREPARING",
    );
    expect(changes).toContainEqual({
      ...defaultOrdersBoardFilters,
      page: 0,
      status: "PREPARING",
    });
  });

  it("places an accessible filter toggle opposite the title and collapses the filter card", async () => {
    const page = adaptOrdersBoardPage({
      content: [],
      page: 0,
      size: 20,
      totalElements: 0,
      totalPages: 0,
    });
    render(
      <OrdersBoardPage
        locale="en"
        scope={scope}
        state={{ kind: "success", page }}
      />,
    );

    const heading = screen.getByRole("heading", { name: "Orders Board" });
    const toggle = screen.getByRole("button", { name: "Hide filters" });
    expect(heading.parentElement).toHaveClass("orders-board-header");
    expect(toggle).toHaveAttribute("aria-controls", "orders-board-filters");
    expect(toggle).toHaveAttribute("aria-expanded", "true");
    expect(screen.getByRole("group", { name: "Order filters" })).toBeVisible();

    await userEvent.click(toggle);
    expect(
      screen.getByRole("button", { name: "Show filters" }),
    ).toHaveAttribute("aria-expanded", "false");
    expect(
      screen.queryByRole("group", { name: "Order filters" }),
    ).not.toBeInTheDocument();

    await userEvent.click(screen.getByRole("button", { name: "Show filters" }));
    expect(screen.getByRole("group", { name: "Order filters" })).toBeVisible();
  });

  it("keeps active filters visible when they return no orders", () => {
    const page = adaptOrdersBoardPage({
      content: [],
      page: 0,
      size: 20,
      totalElements: 0,
      totalPages: 0,
    });
    render(
      <OrdersBoardPage
        filters={{ ...defaultOrdersBoardFilters, status: "CANCELLED" }}
        locale="en"
        onFiltersChange={() => undefined}
        scope={scope}
        state={{ kind: "success", page }}
      />,
    );

    expect(screen.getByRole("group", { name: "Order filters" })).toBeVisible();
    expect(screen.getByRole("combobox", { name: "Status" })).toHaveValue(
      "CANCELLED",
    );
    expect(screen.getByRole("status")).toHaveTextContent("No orders found");
  });

  it("resets pagination for outlet, kitchen, channel, and fulfillment filters", async () => {
    const changes: OrdersBoardFilters[] = [];
    const page = adaptOrdersBoardPage({
      content: [],
      page: 2,
      size: 20,
      totalElements: 0,
      totalPages: 3,
    });
    render(
      <OrdersBoardPage
        filters={{ ...defaultOrdersBoardFilters, page: 2 }}
        kitchenOptions={kitchenOptions}
        locale="en"
        onFiltersChange={(filters) => changes.push(filters)}
        outletOptions={outletOptions}
        scope={scope}
        state={{ kind: "success", page }}
      />,
    );
    await userEvent.selectOptions(
      screen.getByRole("combobox", { name: "Outlet" }),
      "outlet-2",
    );
    await userEvent.selectOptions(
      screen.getByRole("combobox", { name: "Kitchen" }),
      "kitchen-2",
    );
    await userEvent.type(
      screen.getByRole("textbox", { name: "Sales channel" }),
      "channel-2",
    );
    await userEvent.selectOptions(
      screen.getByRole("combobox", { name: "Fulfillment type" }),
      "DELIVERY",
    );
    expect(changes.every((filters) => filters.page === 0)).toBe(true);
    expect(changes).toContainEqual({
      ...defaultOrdersBoardFilters,
      orderType: "DELIVERY",
      page: 0,
    });
  });

  it("converts Riyadh date filters to UTC and resets pagination", async () => {
    const changes: unknown[] = [];
    const page = adaptOrdersBoardPage({
      content: [],
      page: 2,
      size: 20,
      totalElements: 0,
      totalPages: 3,
    });
    render(
      <OrdersBoardPage
        filters={{ ...defaultOrdersBoardFilters, page: 2 }}
        locale="en"
        onFiltersChange={(filters) => changes.push(filters)}
        scope={scope}
        state={{ kind: "success", page }}
      />,
    );
    await userEvent.type(
      screen.getByLabelText("Placed from"),
      "2026-07-30T13:00",
    );
    expect(changes).toContainEqual({
      ...defaultOrdersBoardFilters,
      page: 0,
      placedFrom: parseUtcInstant("2026-07-30T10:00:00Z"),
    });
  });

  it("renders only response-valid permitted actions and handles rejection", async () => {
    const reject = vi.fn();
    const action = vi.fn().mockRejectedValue(new Error("409"));
    const page = adaptOrdersBoardPage({
      content: [{ ...payload[0], validActions: ["ACCEPT"] }],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
    });
    render(
      <OrdersBoardPage
        effectivePermissions={
          new Set([Permission.OrdersOrderAccept, Permission.OrdersOrderManage])
        }
        locale="en"
        onAction={action}
        onActionRejected={reject}
        scope={scope}
        state={{ kind: "success", page }}
      />,
    );
    expect(
      screen.queryByRole("button", { name: "Cancel order" }),
    ).not.toBeInTheDocument();
    await userEvent.click(screen.getByRole("button", { name: "Accept order" }));
    expect(action).toHaveBeenCalledWith(payload[0].id, "ACCEPT", 4);
    expect(reject).toHaveBeenCalledOnce();
  });

  it("opens complete order details even when no transition action is available", async () => {
    const navigate = vi.fn();
    configureRouterNavigation(navigate);
    const page = adaptOrdersBoardPage({
      content: payload,
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
    });

    try {
      render(
        <OrdersBoardPage
          locale="en"
          scope={scope}
          state={{ kind: "success", page }}
        />,
      );

      await userEvent.click(screen.getByRole("button", { name: "Details" }));

      expect(navigate).toHaveBeenCalledWith(
        `/orders/${payload[0].id}`,
        undefined,
      );
    } finally {
      configureRouterNavigation(null);
    }
  });

  it("confirms cancellation with one of ten common reasons before submitting", async () => {
    const user = userEvent.setup();
    const action = vi.fn().mockResolvedValue(undefined);
    const page = adaptOrdersBoardPage({
      content: [{ ...payload[0], validActions: ["CANCEL"] }],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
    });
    render(
      <OrdersBoardPage
        effectivePermissions={new Set([Permission.OrdersOrderCancel])}
        locale="en"
        onAction={action}
        scope={scope}
        state={{ kind: "success", page }}
      />,
    );

    await user.click(screen.getByRole("button", { name: "Cancel order" }));
    const dialog = screen.getByRole("dialog", {
      name: "Confirm order cancellation",
    });
    expect(dialog).toHaveTextContent(
      "Select a reason before continuing. This action cannot be undone.",
    );
    const reasonSelect = screen.getByRole("combobox", {
      name: "Cancellation reason",
    });
    expect(reasonSelect.querySelectorAll("option")).toHaveLength(12);
    expect(
      screen.getByRole("button", { name: "Confirm cancellation" }),
    ).toBeDisabled();

    await user.selectOptions(reasonSelect, "Customer requested cancellation");
    await user.click(
      screen.getByRole("button", { name: "Confirm cancellation" }),
    );

    await waitFor(() => {
      expect(action).toHaveBeenCalledWith(
        payload[0].id,
        "CANCEL",
        4,
        "Customer requested cancellation",
      );
      expect(
        screen.queryByRole("dialog", { name: "Confirm order cancellation" }),
      ).not.toBeInTheDocument();
    });
  });
});
