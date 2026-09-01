import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import { HttpTransportError } from "@shared/api/client/transport-state";
import { CarrierManagementPage } from "./CarrierManagementPage";
import {
  adaptCarrierAssignmentPolicy,
  adaptCourier,
  adaptDeliveryZone,
} from "./model";

const carrier = adaptCourier({
  id: "carrier-1",
  outletId: "outlet-1",
  employeeId: null,
  userId: null,
  code: "RIDER-1",
  displayName: "Abha Rider",
  whatsappNumber: "+966500000001",
  vehicleType: "MOTORCYCLE",
  vehicleRegistration: "ABC-1234",
  notes: "Evening shift",
  autoAssignmentEnabled: true,
  assignmentPriority: 10,
  maxActiveDeliveries: 2,
  activeDeliveries: 1,
  eligibleZoneIds: ["zone-1"],
  lastAssignedAt: "2026-08-26T12:00:00Z",
  status: "ACTIVE",
  availability: "AVAILABLE",
  version: 3,
});
const zone = adaptDeliveryZone({
  id: "zone-1",
  outletId: "outlet-1",
  code: "CENTRE",
  nameEn: "City centre",
  nameAr: "وسط المدينة",
  geometryType: "RADIUS",
  centerLatitude: "18.2",
  centerLongitude: "42.5",
  radiusKm: "5",
  geoJson: null,
  deliveryFee: "8.0000",
  minimumOrder: "0.0000",
  estimatedMinutes: 30,
  currency: "SAR",
  status: "ACTIVE",
});
const policy = adaptCarrierAssignmentPolicy({
  outletId: "outlet-1",
  autoAssignmentEnabled: true,
  selectionStrategy: "LEAST_ACTIVE_THEN_PRIORITY",
  whatsappEnabled: true,
  messageLocale: "ar",
  version: 2,
});

describe("Carrier management", () => {
  it("keeps the placeholder-led Add carrier form collapsed until requested", () => {
    const onSave = vi.fn(() => Promise.resolve());
    render(
      <MemoryRouter>
        <CarrierManagementPage
          canManage
          locale="en"
          onSave={onSave}
          outletId="outlet-1"
          policyState={{ kind: "success", value: policy }}
          state={{
            kind: "success",
            board: { couriers: [], deliveries: [], zones: [zone] },
          }}
        />
      </MemoryRouter>,
    );

    const toggle = screen.getByRole("button", { name: "Add carrier" });
    expect(toggle).toHaveAttribute("aria-expanded", "false");
    expect(screen.queryByPlaceholderText("Carrier name")).toBeNull();

    fireEvent.click(toggle);

    expect(screen.getByRole("button", { name: "Close form" })).toHaveAttribute(
      "aria-expanded",
      "true",
    );
    expect(screen.getByPlaceholderText("Carrier code")).toBeInTheDocument();
    expect(screen.getByPlaceholderText("Carrier name")).toBeInTheDocument();
    expect(screen.getByPlaceholderText("+9665XXXXXXXX")).toBeInTheDocument();
    expect(screen.getByPlaceholderText("Notes (optional)")).toBeInTheDocument();
    expect(
      screen.getByPlaceholderText("Employee UUID (optional)"),
    ).toHaveAttribute("pattern");
    expect(
      screen.getByLabelText("Assignment priority (lower first)"),
    ).toHaveValue(100);
    expect(screen.getByLabelText("Maximum active deliveries")).toHaveValue(1);
    expect(
      screen
        .getByRole("heading", { name: "Add a new carrier" })
        .closest("header"),
    ).toHaveClass("carrier-form-card-heading");
    expect(
      screen.getByText("Delivery zones (none = all zones)").closest("div"),
    ).toHaveClass("carrier-zone-options");
  });

  it("shows the backend field error instead of replacing it with a generic message", () => {
    const mutationError = new HttpTransportError({
      kind: "validation",
      status: 400,
      retryAt: null,
      apiError: {
        code: "validation.failed",
        message: "Validation failed.",
        messageAr: "فشل التحقق من صحة البيانات.",
        details: [],
        fieldErrors: [
          {
            field: "whatsappNumber",
            code: "Pattern",
            message: "must use international E.164 format",
            rejectedValue: null,
          },
        ],
      },
      meta: {
        requestId: "request-1",
        timestamp: "2026-08-27T12:00:00Z",
        locale: "en",
        direction: "LTR",
      },
      supportIds: {},
    });

    render(
      <MemoryRouter>
        <CarrierManagementPage
          canManage
          locale="en"
          mutationError={mutationError}
          mutationFailed
          outletId="outlet-1"
          policyState={{ kind: "success", value: policy }}
          state={{ kind: "empty" }}
        />
      </MemoryRouter>,
    );

    expect(screen.getByRole("alert")).toHaveTextContent("Validation failed.");
    expect(screen.getByRole("alert")).toHaveTextContent(
      "WhatsApp number: must use international E.164 format",
    );
    expect(screen.getByRole("alert")).not.toHaveTextContent(
      "The change could not be saved",
    );
  });

  it("shows operational carrier details and prevents deletion while work is active", () => {
    const onDelete = vi.fn(() => Promise.resolve());
    const onSave = vi.fn(() => Promise.resolve());
    render(
      <MemoryRouter>
        <CarrierManagementPage
          canManage
          locale="en"
          onDelete={onDelete}
          onSave={onSave}
          outletId="outlet-1"
          policyState={{ kind: "success", value: policy }}
          state={{
            kind: "success",
            board: { couriers: [carrier], deliveries: [], zones: [zone] },
          }}
        />
      </MemoryRouter>,
    );

    expect(
      screen.getByRole("heading", { name: "Carrier management" }),
    ).toBeInTheDocument();
    expect(screen.getByText("Abha Rider")).toBeInTheDocument();
    expect(screen.getByText("+966500000001")).toBeInTheDocument();
    expect(screen.getByText(/1\/2 active/)).toBeInTheDocument();
    const detailsToggle = screen.getByText("View and edit details");
    const details = detailsToggle.closest("details");
    expect(details).toHaveClass("carrier-card-details");
    expect(details).not.toHaveAttribute("open");

    fireEvent.click(detailsToggle);

    expect(details).toHaveAttribute("open");
    const inlineEditor = document.querySelector(
      ".carrier-management-edit-form",
    );
    expect(inlineEditor).toBeInTheDocument();
    expect(inlineEditor).toHaveClass("carrier-management-edit-form--inline");
    expect(
      screen
        .getByRole("heading", { name: "Abha Rider details" })
        .closest("header"),
    ).toHaveClass("carrier-form-card-heading");
    expect(
      screen.getByRole("heading", { name: "Carrier identity" }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole("heading", { name: "Vehicle and capacity" }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole("heading", { name: "Coverage and notes" }),
    ).toBeInTheDocument();
    expect(screen.getByText(/Review the changes before saving/)).toBeVisible();
    expect(
      screen.getByText("Delivery zones (none = all zones)").closest("div"),
    ).toHaveClass("carrier-zone-options");
    const remove = screen.getByRole("button", {
      name: "Cannot delete with active deliveries",
    });
    expect(remove).toBeDisabled();
    fireEvent.click(remove);
    expect(onDelete).not.toHaveBeenCalled();
  });

  it("requires confirmation before deleting an idle carrier", async () => {
    const onDelete = vi.fn(() => Promise.resolve());
    render(
      <MemoryRouter>
        <CarrierManagementPage
          canManage
          locale="en"
          onDelete={onDelete}
          outletId="outlet-1"
          policyState={{ kind: "success", value: policy }}
          state={{
            kind: "success",
            board: {
              couriers: [{ ...carrier, activeDeliveries: 0 }],
              deliveries: [],
              zones: [zone],
            },
          }}
        />
      </MemoryRouter>,
    );

    fireEvent.click(screen.getByText("View and edit details"));
    fireEvent.click(screen.getByRole("button", { name: "Delete carrier" }));

    expect(onDelete).not.toHaveBeenCalled();
    expect(
      screen.getByText(/Abha Rider will be permanently removed/),
    ).toBeVisible();
    const deleteButtons = screen.getAllByRole("button", {
      name: "Delete carrier",
    });
    const confirmDelete = deleteButtons.at(-1);
    if (confirmDelete === undefined) throw new Error("confirmation is missing");
    fireEvent.click(confirmDelete);

    await waitFor(() => {
      expect(onDelete).toHaveBeenCalledWith("carrier-1", 3);
    });
  });

  it("submits the outlet assignment policy with its optimistic version", () => {
    const onSavePolicy = vi.fn(() => Promise.resolve());
    render(
      <MemoryRouter>
        <CarrierManagementPage
          canManage
          locale="en"
          onSavePolicy={onSavePolicy}
          outletId="outlet-1"
          policyState={{ kind: "success", value: policy }}
          state={{ kind: "empty" }}
        />
      </MemoryRouter>,
    );

    const rulesToggle = screen.getByRole("button", {
      name: "Automatic assignment rules",
    });
    expect(rulesToggle).toHaveAttribute("aria-expanded", "false");
    expect(screen.queryByLabelText("Selection strategy")).toBeNull();
    fireEvent.click(rulesToggle);
    expect(
      screen.getByRole("button", { name: "Close assignment rules" }),
    ).toHaveAttribute("aria-expanded", "true");

    fireEvent.change(screen.getByLabelText("Selection strategy"), {
      target: { value: "PRIORITY_THEN_LEAST_ACTIVE" },
    });
    const automaticAssignment = screen.getByRole("switch", {
      name: "Enable automatic assignment",
    });
    const whatsappDetails = screen.getByRole("switch", {
      name: "Send delivery details through WhatsApp",
    });
    expect(automaticAssignment).toBeChecked();
    expect(whatsappDetails).toBeChecked();
    fireEvent.click(automaticAssignment);
    expect(automaticAssignment).not.toBeChecked();
    fireEvent.click(automaticAssignment);
    expect(automaticAssignment).toBeChecked();
    fireEvent.click(whatsappDetails);
    expect(whatsappDetails).not.toBeChecked();
    fireEvent.click(whatsappDetails);
    expect(whatsappDetails).toBeChecked();
    fireEvent.click(screen.getByRole("button", { name: "Save rules" }));
    expect(onSavePolicy).toHaveBeenCalledWith({
      outletId: "outlet-1",
      autoAssignmentEnabled: true,
      selectionStrategy: "PRIORITY_THEN_LEAST_ACTIVE",
      whatsappEnabled: true,
      messageLocale: "ar",
      version: 2,
    });
  });
});
