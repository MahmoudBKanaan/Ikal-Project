import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { parseUtcInstant } from "@shared/api/adapters/date-time";
import { OrdersBoardPage } from "./OrdersBoardPage";
import {
  adaptOrderBoardItems,
  adaptOrdersBoardPage,
  approvedNewOrderCues,
  defaultOrdersBoardFilters,
  newOrderCuePolicy,
  OrderActionSubmissionGuard,
  ordersBoardAccess,
  ordersBoardPermissions,
  ordersBoardPrivacyPolicy,
  ordersBoardPollingInterval,
  ordersBoardQueryKey,
  ordersBoardSearchParams,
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
    legalEntityId: "00000000-0000-4000-8000-000000000002",
    brandId: "00000000-0000-4000-8000-000000000003",
    outletId: "00000000-0000-4000-8000-000000000004",
    kitchenId: "00000000-0000-4000-8000-000000000005",
    orderType: "PICKUP",
    status: "PLACED",
    grandTotal: "42.5000",
    currency: "SAR",
    placedAt: "2026-07-30T10:00:00Z",
    createdAt: "2026-07-30T09:59:00Z",
  },
] as const;

describe("Orders Board verified projection", () => {
  it("adapts safe DTO fields with exact money and UTC instants", () => {
    const orders = adaptOrderBoardItems(payload);
    expect(orders[0]?.grandTotal).toEqual({
      amount: "42.5000",
      currency: "SAR",
    });
    expect(orders[0]?.paymentStatus).toBeNull();
    expect(orders[0]?.urgentException).toBeNull();
  });

  it("rejects binary-number totals at the contract edge", () => {
    expect(() =>
      adaptOrderBoardItems([{ ...payload[0], grandTotal: 42.5 }]),
    ).toThrow("Money amount must be a non-negative decimal string");
  });

  it("separates every backend transition permission", () => {
    expect(ordersBoardPermissions).toEqual({
      read: "orders.order.read",
      accept: "orders.order.accept",
      manage: "orders.order.manage",
      complete: "orders.order.complete",
      cancel: "orders.order.cancel",
    });
    expect(ordersBoardAccess(new Set(["orders.order.read"]))).toEqual({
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
      null,
      null,
      null,
      null,
      0,
      20,
    ]);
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
      orderType: "PICKUP",
      placedFrom: parseUtcInstant("2026-07-29T21:00:00Z"),
      placedTo: parseUtcInstant("2026-07-30T20:59:59Z"),
      page: 2,
      size: 50,
    });
    expect(Object.fromEntries(params)).toEqual({
      legalEntityId: "legal",
      brandId: "brand",
      outletId: "outlet",
      kitchenId: "kitchen",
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
        new Set(["orders.order.accept"]),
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
    expect(screen.getByText("SAR 42.5000")).toBeVisible();
    expect(screen.getByText(/13:00/u)).toBeVisible();
    expect(screen.getByText("5 min elapsed")).toBeVisible();
    expect(screen.getByText("Payment: unavailable")).toBeVisible();
    expect(screen.getByText("Exceptions: unavailable")).toBeVisible();
    expect(screen.getByText(payload[0].id).tagName).toBe("BDI");
    rerender(
      <OrdersBoardPage
        locale="ar"
        now={new Date("2026-07-30T10:05:00Z")}
        scope={scope}
        state={{ kind: "success", page }}
      />,
    );
    expect(screen.getByRole("heading", { name: "لوحة الطلبات" })).toBeVisible();
    expect(screen.getByText(/42.5000 ر.س/u)).toBeVisible();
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
      content: [{ ...payload[0], validActions: ["ACCEPT", "CANCEL"] }],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
    });
    render(
      <OrdersBoardPage
        effectivePermissions={new Set(["orders.order.accept"])}
        locale="en"
        onAction={action}
        onActionRejected={reject}
        scope={scope}
        state={{ kind: "success", page }}
      />,
    );
    expect(
      screen.queryByRole("button", { name: "CANCEL" }),
    ).not.toBeInTheDocument();
    await userEvent.click(screen.getByRole("button", { name: "ACCEPT" }));
    expect(action).toHaveBeenCalledWith(payload[0].id, "ACCEPT");
    expect(reject).toHaveBeenCalledOnce();
  });
});
