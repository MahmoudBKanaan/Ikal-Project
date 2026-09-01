import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import { WastePage } from "./WastePage";
import {
  adaptWasteEvent,
  adaptWasteEvents,
  type WasteWorkspace,
} from "./model";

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
    expect(() => adaptWasteEvents({ content: [] })).toThrow("must be an array");
  });

  it("renders the queue, draft editor, and approval detail workflows", async () => {
    const event = adaptWasteEvent(draft);
    const workspace: WasteWorkspace = {
      events: [event],
      selected: event,
      items: [
        {
          id: draft.itemId,
          productVariantId: "variant-1",
          code: "ITEM-1",
          nameEn: "Ingredient",
          nameAr: "مكون",
          baseUnit: "KG",
          reorderLevel: "1.0000",
          status: "ACTIVE",
        },
      ],
      locations: [
        {
          id: draft.locationId,
          outletId: "outlet-1",
          kitchenId: null,
          code: "STORE",
          nameEn: "Main store",
          nameAr: "المخزن",
          locationType: "STORE",
          status: "ACTIVE",
        },
      ],
      lots: [
        {
          id: draft.lotId,
          itemId: draft.itemId,
          lotNumber: "LOT-1",
          expiryDate: "2026-12-31",
          supplierId: null,
          status: "ACTIVE",
        },
      ],
    };
    const actions = {
      onSave: vi.fn(),
      onApprove: vi.fn(),
      onReject: vi.fn(),
      onEvidenceUpload: vi.fn(async (_file, onState) => {
        onState({ phase: "active", fileId: draft.evidenceFileId });
        return draft.evidenceFileId;
      }),
    };
    const renderView = (
      view: "queue" | "detail" | "editor",
      selected = workspace.selected,
      locale: "ar" | "en" = "en",
    ) =>
      render(
        <MemoryRouter>
          <WastePage
            locale={locale}
            view={view}
            workspace={{ ...workspace, selected }}
            submitting={false}
            error={view === "queue" ? "Temporary warning" : null}
            {...actions}
          />
        </MemoryRouter>,
      );

    let page = renderView("queue");
    expect(screen.getByRole("alert")).toHaveTextContent("Temporary warning");
    expect(screen.getByText("Ingredient")).toBeInTheDocument();
    page.unmount();

    page = renderView("detail");
    fireEvent.click(
      screen.getByRole("button", { name: "Approve and post stock movement" }),
    );
    fireEvent.click(screen.getByRole("button", { name: "Reject" }));
    expect(actions.onApprove).toHaveBeenCalledWith(event);
    expect(actions.onReject).toHaveBeenCalledWith(event);
    page.unmount();

    page = renderView("detail", null);
    expect(screen.getByRole("alert")).toHaveTextContent(
      "Waste event is unavailable",
    );
    page.unmount();

    page = renderView("editor");
    fireEvent.change(screen.getByLabelText("Quantity"), {
      target: { value: "3.5000" },
    });
    fireEvent.change(screen.getByLabelText("Reason code"), {
      target: { value: "DAMAGE" },
    });
    fireEvent.change(screen.getByLabelText("Reason notes"), {
      target: { value: "Package damaged" },
    });
    fireEvent.change(screen.getByLabelText("Unit cost"), {
      target: { value: "5.0000" },
    });
    const file = new File(["evidence"], "evidence.pdf", {
      type: "application/pdf",
    });
    fireEvent.change(screen.getByLabelText("Waste evidence"), {
      target: { files: [file] },
    });
    await waitFor(() =>
      expect(screen.getByText(/CLEAN evidence attached/)).toBeInTheDocument(),
    );
    fireEvent.submit(
      screen.getByRole("button", { name: "Save draft" }).closest("form")!,
    );
    expect(actions.onSave).toHaveBeenCalledWith(
      expect.objectContaining({
        quantity: "3.5000",
        reasonCode: "DAMAGE",
        evidenceFileId: draft.evidenceFileId,
      }),
    );
    page.unmount();

    for (const arabicView of ["queue", "detail", "editor"] as const) {
      page = renderView(arabicView, workspace.selected, "ar");
      expect(
        screen.getByRole("heading", { name: "إدارة الهدر" }),
      ).toBeInTheDocument();
      page.unmount();
    }
  });
});
