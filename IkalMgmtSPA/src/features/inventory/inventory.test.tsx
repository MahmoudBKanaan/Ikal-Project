import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { parseUtcInstant } from "@shared/api/adapters/date-time";
import { InventoryPage } from "./InventoryPage";
import {
  adaptInventoryBalances,
  adaptStockMovements,
  inventoryPolicy,
  inventoryQueryKey,
  type InventoryViewModel,
} from "./model";

const scope = {
  company: { id: "company", label: "Ikal" },
  legalEntity: { id: "entity", label: "Entity" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

const data: InventoryViewModel = {
  items: [
    {
      id: "item",
      productVariantId: "variant",
      code: "RICE",
      nameEn: "Rice",
      nameAr: "أرز",
      baseUnit: "KG",
      reorderLevel: "5.0000",
      status: "ACTIVE",
    },
  ],
  locations: [
    {
      id: "from",
      outletId: null,
      kitchenId: "kitchen",
      code: "MAIN",
      nameEn: "Main store",
      nameAr: "المخزن الرئيسي",
      locationType: "KITCHEN_STORE",
      status: "ACTIVE",
    },
    {
      id: "to",
      outletId: "outlet",
      kitchenId: null,
      code: "OUT",
      nameEn: "Outlet store",
      nameAr: "مخزن الفرع",
      locationType: "OUTLET_STORE",
      status: "ACTIVE",
    },
  ],
  lots: [
    {
      id: "lot",
      itemId: "item",
      lotNumber: "LOT-24",
      expiryDate: "2027-01-01",
      supplierId: null,
      status: "ACTIVE",
    },
  ],
  balances: [
    { itemId: "item", locationId: "from", lotId: "lot", quantity: "9.0000" },
  ],
  movements: [
    {
      id: "movement",
      itemId: "item",
      locationId: "from",
      lotId: "lot",
      type: "WASTE",
      quantityDelta: "-2.0000",
      sourceType: "WASTE_EVENT",
      sourceId: "waste",
      transferId: null,
      reason: "DAMAGED",
      occurredAt: parseUtcInstant("2026-08-23T08:00:00Z"),
      actorUserId: "actor",
    },
  ],
  counts: [],
};

const handlers = {
  onSectionChange: vi.fn(),
  onAdjust: vi.fn(async () => undefined),
  onTransfer: vi.fn(async () => undefined),
  onStartCount: vi.fn(async () => undefined),
  onRecordCount: vi.fn(async () => undefined),
  onCompleteCount: vi.fn(async () => undefined),
};

describe("IFM-23 inventory workspace", () => {
  it("keeps exact decimals and rejects arbitrary numeric transport values", () => {
    expect(
      adaptInventoryBalances([
        {
          itemId: "item",
          locationId: "from",
          lotId: "lot",
          quantity: "9.0000",
        },
      ])[0]?.quantity,
    ).toBe("9.0000");
    expect(() =>
      adaptInventoryBalances([
        { itemId: "item", locationId: "from", quantity: 9 },
      ]),
    ).toThrow("must be a non-empty string");
    expect(adaptStockMovements([data.movements[0]])[0]?.quantityDelta).toBe(
      "-2.0000",
    );
  });

  it("keys inventory reads by every scope and locale", () => {
    expect(inventoryQueryKey(scope, "ar")).toEqual([
      "inventory",
      "workspace",
      {
        companyId: "company",
        legalEntityId: "entity",
        brandId: "brand",
        outletId: "outlet",
        kitchenId: "kitchen",
        departmentId: null,
        salesChannelId: null,
        selfId: null,
      },
      "ar",
      null,
      {},
    ]);
  });

  it("exposes derived balances without any direct balance edit control", () => {
    render(
      <InventoryPage
        {...handlers}
        canManage
        data={data}
        locale="en"
        section="balances"
        submitting={false}
      />,
    );
    expect(screen.getByRole("heading", { name: "Inventory" })).toBeVisible();
    expect(screen.getByText("9.0000")).toBeVisible();
    expect(screen.queryByLabelText(/balance/iu)).toBeNull();
    expect(inventoryPolicy.directBalanceEditing).toBe(false);
    expect(inventoryPolicy.balancesDerivedFromMovements).toBe(true);
  });

  it("requires reasons for adjustments and transfers", () => {
    const onAdjust = vi.fn(async () => undefined);
    render(
      <InventoryPage
        {...handlers}
        canManage
        data={data}
        locale="en"
        onAdjust={onAdjust}
        section="movements"
        submitting={false}
      />,
    );
    fireEvent.change(screen.getByLabelText("Item"), {
      target: { value: "item" },
    });
    fireEvent.change(screen.getByLabelText("Location"), {
      target: { value: "from" },
    });
    fireEvent.change(screen.getByLabelText("Quantity delta"), {
      target: { value: "2.5000" },
    });
    const reason = screen.getByLabelText("Reason");
    expect(reason).toBeRequired();
    fireEvent.change(reason, {
      target: { value: "Verified opening correction" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Confirm movement" }));
    expect(onAdjust).toHaveBeenCalledWith(
      expect.objectContaining({
        quantityDelta: "2.5000",
        reason: "Verified opening correction",
      }),
    );
  });
});
