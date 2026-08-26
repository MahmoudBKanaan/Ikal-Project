import { act, render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { MemoryRouter } from "react-router-dom";

import { parseUtcInstant } from "@shared/api/adapters/date-time";
import type { CurrentScope } from "@shared/scope/current-scope";
import type { DashboardProjectionViewModel } from "./dashboard-model";
import { DashboardRuntimePage } from "./DashboardRuntimePage";
import { loadDashboard } from "./api";

vi.mock("./api", () => ({ loadDashboard: vi.fn() }));
vi.mock("@shared/api/use-backend-refresh", () => ({
  useBackendRefresh: () => 0,
}));

const scope = (brandId: string): CurrentScope => ({
  company: { id: "00000000-0000-4000-8000-000000000001", label: "Ikal" },
  legalEntity: null,
  brand: { id: brandId, label: brandId },
  outlet: null,
  kitchen: null,
});

const projection = (complaints: number): DashboardProjectionViewModel => ({
  state: "success",
  generatedAt: parseUtcInstant("2030-01-01T00:00:00Z"),
  orderKpis: null,
  unresolvedComplaints: complaints,
  openApplications: null,
  pendingHrRequests: null,
  inventoryItems: null,
  finance: null,
  securityAlerts: null,
  quickActions: [],
});

describe("DashboardRuntimePage", () => {
  beforeEach(() => vi.mocked(loadDashboard).mockReset());

  it("uses only the dashboard operation and ignores a stale prior-scope result", async () => {
    let resolveFirst!: (value: DashboardProjectionViewModel) => void;
    let resolveSecond!: (value: DashboardProjectionViewModel) => void;
    vi.mocked(loadDashboard)
      .mockReturnValueOnce(
        new Promise((resolve) => {
          resolveFirst = resolve;
        }),
      )
      .mockReturnValueOnce(
        new Promise((resolve) => {
          resolveSecond = resolve;
        }),
      );

    const firstScope = scope("00000000-0000-4000-8000-000000000010");
    const secondScope = scope("00000000-0000-4000-8000-000000000020");
    const { rerender } = render(
      <MemoryRouter>
        <DashboardRuntimePage locale="en" scope={firstScope} />
      </MemoryRouter>,
    );
    const firstSignal = vi.mocked(loadDashboard).mock.calls[0]?.[2];

    rerender(
      <MemoryRouter>
        <DashboardRuntimePage locale="en" scope={secondScope} />
      </MemoryRouter>,
    );
    expect(firstSignal?.aborted).toBe(true);
    expect(loadDashboard).toHaveBeenCalledTimes(2);

    await act(async () => {
      resolveSecond(projection(8));
      await Promise.resolve();
    });
    expect(screen.getByRole("link", { name: "8" })).toBeInTheDocument();

    await act(async () => {
      resolveFirst(projection(99));
      await Promise.resolve();
    });
    expect(screen.queryByRole("link", { name: "99" })).not.toBeInTheDocument();
    expect(screen.getByRole("link", { name: "8" })).toBeInTheDocument();
  });
});
