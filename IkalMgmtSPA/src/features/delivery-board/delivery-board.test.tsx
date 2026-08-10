import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { DeliveryBoardPage } from "./DeliveryBoardPage";
import {
  deliveryBoardQueryKey,
  deliveryBoardDisplayPolicy,
  deliveryBoardPrivacyPolicy,
  deliveryPermissionContract,
  inactiveDeliveryBoard,
  mayAccessDeliveryBoard,
} from "./model";

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

describe("Delivery Board quarantine", () => {
  it("does not invent permissions or functional delivery data", () => {
    expect(deliveryPermissionContract).toBeNull();
    expect(mayAccessDeliveryBoard(new Set(["delivery.admin"]))).toBe(false);
    expect(inactiveDeliveryBoard()).toEqual({
      deliveries: [],
      contractStatus: "inactive",
    });
  });

  it("keys any future read by all five scope dimensions", () => {
    expect(deliveryBoardQueryKey(scope)).toEqual([
      "delivery",
      "board",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
    ]);
  });

  it("defines fail-closed privacy and backend-authoritative display policies", () => {
    expect(deliveryBoardPrivacyPolicy).toEqual({
      persist: false,
      urlFields: [
        "customer",
        "courier",
        "phone",
        "address",
        "coordinates",
        "route",
      ],
      logPayloads: false,
      analyticsPayloads: false,
      fixturesContainPii: false,
    });
    expect(deliveryBoardDisplayPolicy).toEqual({
      timeZone: "Asia/Riyadh",
      moneySource: "backend-exact-values",
      directionSource: "locale-and-backend-meta",
      bidiIsolation: true,
      liveTracking: "prohibited-until-approved",
    });
  });

  it("renders localized post-MVP status without fake functionality", () => {
    const { rerender } = render(
      <DeliveryBoardPage locale="en" scope={scope} />,
    );
    expect(
      screen.getByRole("heading", { name: "Delivery Board" }),
    ).toBeVisible();
    expect(
      screen.getByText("Delivery is deferred until after MVP"),
    ).toBeVisible();
    rerender(<DeliveryBoardPage locale="ar" scope={scope} />);
    expect(screen.getByRole("heading", { name: "لوحة التوصيل" })).toBeVisible();
  });

  it("handles permission and concealed not-found states safely", () => {
    const { rerender } = render(
      <DeliveryBoardPage
        locale="en"
        scope={scope}
        state={{ kind: "permission-limited" }}
      />,
    );
    expect(screen.getByText("Delivery access is unavailable")).toBeVisible();
    rerender(
      <DeliveryBoardPage
        locale="en"
        scope={scope}
        state={{ kind: "not-found" }}
      />,
    );
    expect(screen.getByRole("alert")).toHaveTextContent("Page unavailable");
  });

  it.each([
    ["loading", "Checking the delivery contract", "status", "true"],
    ["empty", "No delivery data", "status", null],
    ["filtered-empty", "No matching delivery results", "status", null],
    ["validation", "The request could not be validated", "alert", null],
    ["conflict", "The server data has changed", "alert", null],
    ["rate-limited", "Too many requests", "alert", null],
    ["integration-error", "Delivery service is unavailable", "alert", null],
    ["offline", "You are offline", "alert", null],
    ["disabled", "Delivery is disabled", "status", null],
    ["submitting", "Submitting request", "status", "true"],
  ] as const)(
    "renders the %s state accessibly",
    (kind, expected, role, busy) => {
      render(<DeliveryBoardPage locale="en" scope={scope} state={{ kind }} />);
      const stateRegion = screen.getByRole(role);
      expect(stateRegion).toHaveTextContent(expected);
      if (busy) {
        expect(stateRegion).toHaveAttribute("aria-busy", busy);
      }
    },
  );

  it("does not render scope or sensitive operational values into the dormant page", () => {
    const { container } = render(
      <DeliveryBoardPage locale="en" scope={scope} />,
    );
    expect(container).not.toHaveTextContent("company");
    expect(container).not.toHaveTextContent("outlet");
    expect(container.querySelector("[data-query-scope]")).toBeNull();
    expect(container.querySelector("button")).toBeNull();
    expect(container.querySelector("a")).toBeNull();
    expect(container).not.toHaveTextContent(/GPS|live tracking|تتبع مباشر/u);
  });
});
