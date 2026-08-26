import { act, render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { Permission } from "@shared/permissions/permission-catalogue";
import { parseUtcInstant } from "@shared/api/adapters/date-time";
import type { CurrentScope } from "@shared/scope/current-scope";
import { CustomerListRuntimePage } from "./CustomerListRuntimePage";
import { loadCustomers } from "./api";

vi.mock("./api", () => ({ loadCustomers: vi.fn(), exportCustomers: vi.fn() }));
vi.mock("@shared/api/use-backend-refresh", () => ({
  useBackendRefresh: () => 0,
}));
const scope = (brand: string): CurrentScope => ({
  company: { id: "00000000-0000-4000-8000-000000000001", label: "Ikal" },
  legalEntity: null,
  brand: { id: brand, label: brand },
  outlet: null,
  kitchen: null,
});
const session: CurrentUserSession = {
  userId: "user",
  ikalCompanyId: "00000000-0000-4000-8000-000000000001",
  userType: "INTERNAL",
  status: "ACTIVE",
  mfaEnabled: false,
  effectivePermissions: [Permission.CustomerRead],
  resolvedScopes: [],
};
const page = (name: string) => ({
  customers: [
    {
      id: "00000000-0000-4000-8000-000000000010",
      fullName: name,
      maskedPhone: "********1234",
      maskedEmail: "c***@example.test",
      status: "ACTIVE",
      createdAt: parseUtcInstant("2026-08-23T00:00:00Z"),
    },
  ],
  page: 0,
  size: 20,
  totalElements: 1,
  totalPages: 1,
});
describe("CustomerListRuntimePage scope eviction", () => {
  it("aborts the prior-scope read and never renders its stale result", async () => {
    let first!: (value: ReturnType<typeof page>) => void,
      second!: (value: ReturnType<typeof page>) => void;
    vi.mocked(loadCustomers)
      .mockReturnValueOnce(
        new Promise((resolve) => {
          first = resolve;
        }),
      )
      .mockReturnValueOnce(
        new Promise((resolve) => {
          second = resolve;
        }),
      );
    const { rerender } = render(
      <CustomerListRuntimePage
        locale="en"
        scope={scope("brand-1")}
        session={session}
      />,
    );
    const signal = vi.mocked(loadCustomers).mock.calls[0]?.[2];
    rerender(
      <CustomerListRuntimePage
        locale="en"
        scope={scope("brand-2")}
        session={session}
      />,
    );
    expect(signal?.aborted).toBe(true);
    expect(loadCustomers).toHaveBeenCalledTimes(2);
    await act(async () => {
      second(page("Current customer"));
      await Promise.resolve();
    });
    expect(screen.getByText("Current customer")).toBeInTheDocument();
    await act(async () => {
      first(page("Stale customer"));
      await Promise.resolve();
    });
    expect(screen.queryByText("Stale customer")).not.toBeInTheDocument();
  });
});
