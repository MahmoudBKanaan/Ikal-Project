import { render, screen, within } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it } from "vitest";

import { parseMoney } from "@shared/api/adapters/money";
import { parseUtcInstant } from "@shared/api/adapters/date-time";
import type { CurrentScope } from "@shared/scope/current-scope";
import { DashboardPage } from "./DashboardPage";
import type {
  DashboardProjectionViewModel,
  DashboardTransientState,
} from "./dashboard-model";

const emptyScope: CurrentScope = {
  company: null,
  legalEntity: null,
  brand: null,
  outlet: null,
  kitchen: null,
};

describe("DashboardPage", () => {
  it.each<DashboardTransientState>([
    "loading",
    "empty",
    "filtered-empty",
    "permission-limited",
    "validation",
    "conflict",
    "rate-limited",
    "integration-error",
    "offline",
    "disabled",
  ])("renders the %s state without exposing data", (state) => {
    render(
      <DashboardPage locale="en" scope={emptyScope} viewState={{ state }} />,
    );
    expect(screen.getByRole("status")).toBeInTheDocument();
    expect(screen.queryByText("SAR 123.45")).not.toBeInTheDocument();
  });

  it("renders the minimum backend projection with exact money and Riyadh time", () => {
    const projection: DashboardProjectionViewModel = {
      state: "success",
      generatedAt: parseUtcInstant("2030-01-01T12:00:00Z"),
      orderKpis: {
        orderCount: 3,
        total: parseMoney({ amount: "123.45", currency: "SAR" }),
        stages: [{ code: "PREPARING", count: 2 }],
      },
      unresolvedComplaints: 1,
      openApplications: 4,
      pendingHrRequests: 2,
      inventoryItems: 7,
      finance: {
        purchaseOrders: 3,
        payrollRuns: 2,
        unpostedJournals: 1,
      },
      securityAlerts: 1,
      quickActions: [
        {
          code: "orders.create",
          label: "Create order",
          enabled: true,
          href: "/orders/new",
        },
        { code: "orders.open", label: "Open orders", enabled: false },
      ],
    };

    render(
      <MemoryRouter>
        <DashboardPage locale="en" scope={emptyScope} viewState={projection} />
      </MemoryRouter>,
    );
    expect(screen.getByText("SAR 123.45")).toBeInTheDocument();
    expect(screen.getByText("PREPARING")).toHaveAttribute("dir", "auto");
    expect(screen.getByText("Open orders")).toBeDisabled();
    expect(screen.getByText("Purchase orders")).toBeInTheDocument();
    expect(screen.getByText("Payroll runs")).toBeInTheDocument();
    expect(screen.getByText("Unposted journals")).toBeInTheDocument();
    const quickActions = screen.getByRole("region", { name: "Quick actions" });
    expect(
      within(quickActions).getByRole("link", { name: "Create order" }),
    ).toHaveAttribute("href", "/orders/new");
    expect(
      within(quickActions).getByRole("button", { name: "Open orders" }),
    ).toBeDisabled();
    expect(within(quickActions).getAllByRole("listitem")).toHaveLength(2);
    expect(screen.getByText(/15:00/u)).toBeInTheDocument();
    expect(screen.queryByText("Contract status")).not.toBeInTheDocument();
  });

  it("omits cards and finance submetrics the backend did not authorize", () => {
    const projection: DashboardProjectionViewModel = {
      state: "success",
      generatedAt: parseUtcInstant("2030-01-01T12:00:00Z"),
      orderKpis: null,
      unresolvedComplaints: 2,
      openApplications: null,
      pendingHrRequests: null,
      inventoryItems: null,
      finance: { purchaseOrders: null, payrollRuns: null, unpostedJournals: 1 },
      securityAlerts: null,
      quickActions: [],
    };

    render(
      <MemoryRouter>
        <DashboardPage locale="en" scope={emptyScope} viewState={projection} />
      </MemoryRouter>,
    );
    expect(screen.getByText("Unresolved complaints")).toBeInTheDocument();
    expect(screen.getByText("Unposted journals")).toBeInTheDocument();
    expect(screen.queryByText("Orders")).not.toBeInTheDocument();
    expect(screen.queryByText("Inventory items")).not.toBeInTheDocument();
    expect(screen.queryByText(/Payroll runs/u)).not.toBeInTheDocument();
  });

  it("renders Arabic RTL copy without changing identifiers", () => {
    render(<DashboardPage locale="ar" scope={emptyScope} />);
    expect(screen.getByRole("heading", { level: 1 })).toHaveTextContent(
      "لوحة التحكم",
    );
    expect(screen.getByText("IFM-DASHBOARD-PROJECTION")).toBeInTheDocument();
    expect(screen.queryByText("حالة العقد")).not.toBeInTheDocument();
  });
});
