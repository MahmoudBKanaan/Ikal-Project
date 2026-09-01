import { render, screen, waitFor, within } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { apiRequest } from "@shared/api/client/request";
import { LuqmaPolicyManager } from "./LuqmaPolicyManager";

vi.mock("@shared/api/client/request", () => ({ apiRequest: vi.fn() }));

const request = vi.mocked(apiRequest);

describe("Luqma policy management", () => {
  beforeEach(() => request.mockReset());

  it("shows every backend policy used by the Luqma information screen", async () => {
    request.mockImplementationOnce(
      (options) =>
        Promise.resolve({
          data: options.parseData({
            content: [
              {
                id: "8e7f0140-096e-44ca-8de7-43c04346ebed",
                type: "DELIVERY_POLICY",
                version: "3.1",
                titleEn: "Delivery policy",
                titleAr: "سياسة التوصيل",
                bodyEn: "<h2>Serviceability</h2><p>Backend-owned rules.</p>",
                bodyAr: "<h2>إمكانية الخدمة</h2><p>قواعد الخادم.</p>",
                status: "PUBLISHED",
                publishedAt: "2026-08-15T18:42:41.749132Z",
                lockVersion: 0,
              },
            ],
          }),
        }) as never,
    );

    render(<LuqmaPolicyManager canManage canPublish canRead locale="en" />);

    await waitFor(() => {
      expect(screen.getByDisplayValue("Delivery policy")).toBeVisible();
    });
    const policyNavigation = screen.getByRole("navigation", {
      name: "Policy types",
    });
    expect(within(policyNavigation).getAllByRole("button")).toHaveLength(6);
    expect(screen.getByText("v3.1")).toBeVisible();
    expect(screen.getByRole("button", { name: /Delivery/u })).toHaveAttribute(
      "aria-pressed",
      "true",
    );
    expect(
      screen.getByRole("button", { name: /Cancellation & refunds/u }),
    ).toBeVisible();
  });
});
