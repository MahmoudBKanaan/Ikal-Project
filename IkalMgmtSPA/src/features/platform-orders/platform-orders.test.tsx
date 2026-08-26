import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { resolveRoute } from "../../routes/route-config";
import {
  adaptPlatformOrderDetail,
  adaptPlatformOrderQueue,
  type PlatformOrderDetail,
} from "./model";
import { PlatformOrdersPage } from "./PlatformOrdersPage";

const id = "123e4567-e89b-42d3-a456-426614174000";
const summary = {
  id,
  providerCode: "JAHEZ",
  externalEventId: "event-11",
  externalOrderId: "external-7",
  eventSequence: 11,
  providerOccurredAt: "2026-08-23T10:00:00Z",
  status: "FAILED",
  orderId: null,
  processingAttemptCount: 1,
  failureCode: "MAPPING_ERROR",
  eventDisposition: "ACCEPTED",
  createdAt: "2026-08-23T10:00:01Z",
};

describe("IFM-48 platform order operations", () => {
  it("registers restricted queue, detail, map and reprocess routes", () => {
    expect(resolveRoute("/platform-orders")).toBe("platform-orders");
    expect(resolveRoute(`/platform-orders/${id}`)).toBe(
      "platform-order-detail",
    );
    expect(resolveRoute(`/platform-orders/${id}/map`)).toBe(
      "platform-order-map",
    );
    expect(resolveRoute(`/platform-orders/${id}/reprocess`)).toBe(
      "platform-order-reprocess",
    );
  });

  it("shows an under-development card on the queue landing page", () => {
    const values = adaptPlatformOrderQueue({
      content: [
        {
          ...summary,
          failureCode: "DUPLICATE_EXTERNAL_ID",
          eventDisposition: "DUPLICATE_EXTERNAL_ID",
        },
        {
          ...summary,
          id: crypto.randomUUID(),
          failureCode: "OUT_OF_ORDER",
          eventDisposition: "OUT_OF_ORDER",
        },
      ],
    });
    render(
      <PlatformOrdersPage
        locale="en"
        view="queue"
        data={values}
        rawAuthorized={false}
        submitting={false}
        onAction={vi.fn()}
      />,
    );
    expect(
      screen.getByTestId("platform-orders-development-card"),
    ).toHaveTextContent("Under development");
    expect(
      screen.getByTestId("platform-orders-development-card"),
    ).toHaveTextContent(
      "This feature is currently under development and will be available soon.",
    );
    expect(screen.queryByText("DUPLICATE_EXTERNAL_ID")).not.toBeInTheDocument();
    expect(screen.queryByText("OUT_OF_ORDER")).not.toBeInTheDocument();
  });

  it("localizes the under-development card in Arabic", () => {
    render(
      <PlatformOrdersPage
        locale="ar"
        view="queue"
        data={[]}
        rawAuthorized={false}
        submitting={false}
        onAction={vi.fn()}
      />,
    );
    expect(
      screen.getByTestId("platform-orders-development-card"),
    ).toHaveTextContent("قيد التطوير");
    expect(
      screen.getByTestId("platform-orders-development-card"),
    ).toHaveTextContent("هذه الميزة قيد التطوير حالياً وستكون متاحة قريباً.");
  });

  it("blocks invalid mapping and exposes the validation issue", () => {
    renderPage(detail(false, "menuItemId is invalid"), "map", vi.fn());
    expect(screen.getAllByText("menuItemId is invalid")).toHaveLength(2);
    expect(
      screen.getByRole("button", { name: "Map to authoritative order" }),
    ).toBeDisabled();
  });

  it("allows an explicit successful reprocess after validation", () => {
    const action = vi.fn().mockResolvedValue(undefined);
    renderPage(detail(true, null), "reprocess", action);
    fireEvent.click(
      screen.getByRole("button", { name: "Explicitly reprocess" }),
    );
    expect(action).toHaveBeenCalledWith("reprocess");
  });
});

function detail(valid: boolean, issue: string | null): PlatformOrderDetail {
  return adaptPlatformOrderDetail({
    summary,
    salesChannelId: crypto.randomUUID(),
    integrationAccountId: crypto.randomUUID(),
    payloadHash: "0".repeat(64),
    lastError: issue,
    lastAttemptAt: "2026-08-23T10:01:00Z",
    rawPayloadRestricted: true,
    rawPayloadAuthorized: false,
    rawPayload: null,
    mappingValidation: {
      valid,
      issue,
      brandId: valid ? crypto.randomUUID() : null,
      outletId: null,
      itemCount: valid ? 2 : 0,
    },
  });
}

function renderPage(
  value: PlatformOrderDetail,
  view: "map" | "reprocess",
  action: (operation: "map" | "reprocess") => Promise<void>,
) {
  render(
    <PlatformOrdersPage
      locale="en"
      view={view}
      data={value}
      rawAuthorized={false}
      submitting={false}
      onAction={action}
    />,
  );
}
