import { describe, expect, it } from "vitest";
import { adaptWasteEvent } from "./model";

const draft = Object.freeze({
  id: "00000000-0000-4000-8000-000000000042",
  locationId: "00000000-0000-4000-8000-000000000001",
  itemId: "00000000-0000-4000-8000-000000000002",
  lotId: "00000000-0000-4000-8000-000000000003",
  quantity: "2.1250",
  reasonCode: "SPOILAGE",
  reasonNotes: "Damaged package",
  unitCost: "4.5000",
  totalCost: "9.5625",
  currency: "SAR",
  evidenceFileId: "00000000-0000-4000-8000-000000000004",
  occurredAt: "2026-08-21T10:00:00Z",
  status: "DRAFT",
  stockMovementId: null,
  allowedActions: ["UPDATE", "APPROVE", "REJECT"],
});

describe("IFM-42 waste transport adapter", () => {
  it("keeps exact decimal strings and trusts server-provided lifecycle actions", () => {
    const event = adaptWasteEvent(draft);
    expect(event.quantity).toBe("2.1250");
    expect(event.unitCost).toBe("4.5000");
    expect(event.totalCost).toBe("9.5625");
    expect(event.allowedActions).toEqual(["UPDATE", "APPROVE", "REJECT"]);
  });

  it("fails closed for floating-point JSON or invented lifecycle actions", () => {
    expect(() => adaptWasteEvent({ ...draft, quantity: 2.125 })).toThrow(
      "must be text",
    );
    expect(() =>
      adaptWasteEvent({ ...draft, allowedActions: ["DELETE"] }),
    ).toThrow("unknown action");
  });
});
