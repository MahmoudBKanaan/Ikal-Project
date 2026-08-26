import { describe, expect, it, vi } from "vitest";
import {
  ComplaintMutationGuard,
  complaintHistoryContract,
  invalidateAfterComplaintMutation,
  requireComplaintClosureConfirmation,
} from "./mutation-safety";

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

describe("complaint mutation safety", () => {
  it("requires and normalizes a closure reason before confirmation", () => {
    const confirm = vi.fn(() => true);
    expect(
      requireComplaintClosureConfirmation(
        { complaintId: "id", reason: " " },
        confirm,
      ),
    ).toBe(false);
    expect(
      requireComplaintClosureConfirmation(
        { complaintId: "id", reason: "  resolved  " },
        confirm,
      ),
    ).toBe(true);
    expect(confirm).toHaveBeenCalledWith({
      complaintId: "id",
      reason: "resolved",
    });
  });
  it("prevents duplicate mutation submission", () => {
    const guard = new ComplaintMutationGuard();
    expect(guard.begin("id")).toBe(true);
    expect(guard.begin("id")).toBe(false);
    guard.finish("id");
    expect(guard.begin("id")).toBe(true);
  });
  it("invalidates queue, detail, dashboard, and customer complaint views", async () => {
    const invalidateQueries = vi.fn(() => Promise.resolve());
    await invalidateAfterComplaintMutation(
      { invalidateQueries } as never,
      scope,
      "complaint",
      "customer",
    );
    expect(invalidateQueries).toHaveBeenCalledTimes(4);
    expect(invalidateQueries).toHaveBeenCalledWith({
      queryKey: ["dashboard", "company", "legal", "brand", "outlet", "kitchen"],
      refetchType: "active",
    });
  });
  it("exposes server-owned history, thread, rejection, and reopen contracts", () => {
    expect(complaintHistoryContract).toEqual({
      immutableStatusHistoryAvailable: true,
      replyThreadReadAvailable: true,
      rejectionAvailable: true,
      reopenAvailable: true,
    });
  });
});
