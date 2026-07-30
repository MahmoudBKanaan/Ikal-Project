import { render, screen } from "@testing-library/react";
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
      securityAlerts: 1,
      quickActions: [
        { code: "orders.open", label: "Open orders", enabled: false },
      ],
    };

    render(
      <DashboardPage locale="en" scope={emptyScope} viewState={projection} />,
    );
    expect(screen.getByText("SAR 123.45")).toBeInTheDocument();
    expect(screen.getByText("PREPARING")).toHaveAttribute("dir", "auto");
    expect(screen.getByText("Open orders")).toBeDisabled();
    expect(screen.getByText(/15:00/u)).toBeInTheDocument();
  });

  it("renders Arabic RTL copy without changing identifiers", () => {
    render(<DashboardPage locale="ar" scope={emptyScope} />);
    expect(screen.getByRole("heading", { level: 1 })).toHaveTextContent(
      "لوحة التحكم",
    );
    expect(screen.getByText("IFM-DASHBOARD-PROJECTION")).toBeInTheDocument();
  });
});
