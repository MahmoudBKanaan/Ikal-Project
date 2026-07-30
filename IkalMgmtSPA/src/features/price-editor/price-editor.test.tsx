import { describe, expect, it } from "vitest";
import { fireEvent, render, screen } from "@testing-library/react";
import { PriceEditorPage } from "./PriceEditorPage";
import {
  adaptPrice,
  isExactPrice,
  priceEditorAccess,
  priceEditorQueryKey,
  priceMutationFailureState,
} from "./model";
import {
  affectedPriceQueryKeys,
  invalidateAfterPriceMutation,
} from "./mutation-safety";

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;
const dto = {
  id: "price",
  menuItemId: "item",
  outletId: null,
  salesChannelId: null,
  price: "12.3400",
  currency: "SAR",
  taxIncluded: true,
  validFrom: "2026-07-29",
  validTo: null,
  status: "ACTIVE",
};

describe("Price Editor contract", () => {
  it("accepts exact decimal strings and rejects JSON numbers", () => {
    expect(adaptPrice(dto).amount).toBe("12.3400");
    expect(() => adaptPrice({ ...dto, price: 12.34 })).toThrow(
      "exact non-negative decimal string",
    );
  });

  it.each([
    ["0", true],
    ["12.3400", true],
    ["0.0001", true],
    ["01.00", false],
    ["1.00000", false],
    ["-1", false],
    [1.2, false],
  ])("validates exact decimal input %s", (value, expected) => {
    expect(isExactPrice(value)).toBe(expected);
  });

  it("keys reads by every scope dimension and item", () => {
    expect(priceEditorQueryKey(scope, "item")).toEqual([
      "menu",
      "price-editor",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
      "item",
    ]);
  });

  it("separates read and mutation permissions", () => {
    expect(priceEditorAccess(new Set(["menu.read"]))).toEqual({
      mayLoad: true,
      mayMutate: false,
    });
  });

  it("renders exact backend money and date-only values in English and Arabic", () => {
    const price = adaptPrice(dto);
    const { rerender } = render(
      <PriceEditorPage
        locale="en"
        scope={scope}
        state={{ kind: "success", prices: [price], canManage: false }}
      />,
    );
    expect(
      screen.getByRole("heading", { name: "SAR 12.3400" }),
    ).toHaveAttribute("dir", "ltr");
    expect(screen.getByText("29/07/2026")).toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: "Edit" }),
    ).not.toBeInTheDocument();
    expect(screen.queryByText("outlet")).not.toBeInTheDocument();

    rerender(
      <PriceEditorPage
        locale="ar"
        scope={scope}
        state={{ kind: "success", prices: [price], canManage: true }}
      />,
    );
    expect(
      screen.getByRole("heading", { name: "12.3400 ر.س" }),
    ).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "تعديل" })).toBeInTheDocument();
    expect(
      screen.getByRole("button", { name: "إلغاء التفعيل" }),
    ).toBeInTheDocument();
  });

  it.each([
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
    "submitting",
  ] as const)("renders the %s state", (kind) => {
    render(<PriceEditorPage locale="en" scope={scope} state={{ kind }} />);
    expect(
      screen.getByRole(kind === "validation" ? "alert" : "status"),
    ).toBeInTheDocument();
  });

  it("rejects invalid date-only values before rendering", () => {
    expect(() => adaptPrice({ ...dto, validFrom: "2026-02-30" })).toThrow(
      "valid date-only",
    );
  });

  it("submits exact strings and backend-provided scope choices", () => {
    const create = vi.fn();
    const confirm = vi.fn(() => true);
    render(
      <PriceEditorPage
        locale="en"
        confirmPriceChange={confirm}
        onCreatePrice={create}
        scope={scope}
        state={{
          kind: "success",
          prices: [],
          canManage: true,
          outlets: [{ id: "outlet-1", label: "Riyadh outlet" }],
          salesChannels: [{ id: "channel-1", label: "Pickup" }],
        }}
      />,
    );
    fireEvent.change(screen.getByLabelText("Outlet"), {
      target: { value: "outlet-1" },
    });
    fireEvent.change(screen.getByLabelText("Sales channel"), {
      target: { value: "channel-1" },
    });
    fireEvent.change(screen.getByLabelText("Exact amount"), {
      target: { value: "10.2500" },
    });
    fireEvent.change(screen.getByLabelText("Valid from"), {
      target: { value: "2026-08-01" },
    });
    fireEvent.click(screen.getByLabelText("Tax included"));
    fireEvent.click(screen.getByRole("button", { name: "Create price" }));
    expect(create).toHaveBeenCalledWith({
      outletId: "outlet-1",
      salesChannelId: "channel-1",
      price: "10.2500",
      currency: "SAR",
      taxIncluded: "true",
      validFrom: "2026-08-01",
      validTo: "",
    });
    expect(confirm).toHaveBeenCalledWith({
      itemLabel: "Current item",
      outletLabel: "Riyadh outlet",
      salesChannelLabel: "Pickup",
      exactAmount: "10.2500",
      currency: "SAR",
      taxIncluded: true,
      validFrom: "2026-08-01",
      validTo: null,
    });
  });

  it("maps backend overlap validation without client authority", () => {
    expect(priceMutationFailureState(409)).toBe("conflict");
    expect(priceMutationFailureState(422)).toBe("validation");
    expect(priceMutationFailureState(500)).toBe("integration-error");
  });

  it("does not mutate when audited confirmation is declined", () => {
    const create = vi.fn();
    render(
      <PriceEditorPage
        confirmPriceChange={() => false}
        locale="en"
        onCreatePrice={create}
        scope={scope}
        state={{ kind: "success", prices: [], canManage: true }}
      />,
    );
    fireEvent.change(screen.getByLabelText("Exact amount"), {
      target: { value: "1.00" },
    });
    fireEvent.change(screen.getByLabelText("Valid from"), {
      target: { value: "2026-08-01" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Create price" }));
    expect(create).not.toHaveBeenCalled();
  });

  it("invalidates scoped price, item, menu, and protected-preview keys", async () => {
    const invalidateQueries = vi.fn(() => Promise.resolve());
    await invalidateAfterPriceMutation(
      { invalidateQueries } as never,
      scope,
      "item",
    );
    const keys = affectedPriceQueryKeys(scope, "item");
    expect(keys).toHaveLength(5);
    expect(invalidateQueries).toHaveBeenCalledTimes(5);
    expect(invalidateQueries).toHaveBeenCalledWith({
      queryKey: [
        "public-preview",
        "menu-item",
        "company",
        "legal",
        "brand",
        "outlet",
        "kitchen",
        "item",
      ],
      refetchType: "active",
    });
  });
});
