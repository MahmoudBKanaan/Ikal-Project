import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { ComplaintsPage } from "./ComplaintsPage";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  adaptComplaintSummary,
  adaptComplaintDetail,
  adaptComplaintQueuePage,
  complaintAccess,
  complaintDisplayPolicy,
  complaintPrivacyPolicy,
  complaintsQueryKey,
} from "./model";

vi.mock("@shared/ui/confirmation-flow", () => ({
  requestConfirmation: vi.fn(() => Promise.resolve(true)),
  requestTextInput: vi.fn(() => Promise.resolve("staff reply body")),
}));

const id = "00000000-0000-4000-8000-000000000001";
const fileId = "00000000-0000-4000-8000-000000000002";
const messageId = "00000000-0000-4000-8000-000000000003";
const historyId = "00000000-0000-4000-8000-000000000004";
const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

function summaryPayload(overrides: Record<string, unknown> = {}) {
  return {
    id,
    customerId: null,
    orderId: id,
    brandId: id,
    category: "SERVICE",
    subject: "الخدمة",
    descriptionSnippet: "Masked queue snippet",
    status: "OPEN",
    priority: "HIGH",
    assignedTo: null,
    createdAt: "2026-07-30T10:00:00Z",
    closedAt: null,
    validActions: ["ASSIGN", "REPLY", "REJECT", "CLOSE"],
    ...overrides,
  };
}

function detailPayload(overrides: Record<string, unknown> = {}) {
  return {
    ...summaryPayload(),
    customerName: "Amina Customer",
    customerEmail: "amina@example.test",
    customerPhone: "+966500000001",
    description: "The package and meal were damaged",
    messages: [
      {
        id: messageId,
        authorUserId: id,
        body: "We are reviewing this",
        customerVisible: true,
        createdAt: "2026-07-30T10:05:00Z",
      },
      {
        id: historyId,
        authorUserId: id,
        body: "Internal staff note",
        customerVisible: false,
        createdAt: "2026-07-30T10:06:00Z",
      },
    ],
    statusHistory: [
      {
        id: historyId,
        fromStatus: "OPEN",
        toStatus: "IN_REVIEW",
        changedBy: id,
        reason: null,
        changedAt: "2026-07-30T10:04:00Z",
      },
    ],
    attachments: [
      {
        id,
        fileAssetId: fileId,
        filename: "evidence.webp",
        contentType: "image/webp",
        sizeBytes: 1536,
        createdAt: "2026-07-30T10:01:00Z",
        scanStatus: "CLEAN",
        fileStatus: "ACTIVE",
        downloadable: true,
      },
    ],
    ...overrides,
  };
}

describe("Complaints contract foundation", () => {
  it("adapts the implemented response", () => {
    expect(adaptComplaintSummary(summaryPayload())).toMatchObject({
      id,
      category: "SERVICE",
      status: "OPEN",
      priority: "HIGH",
      descriptionSnippet: "Masked queue snippet",
    });
  });
  it("rejects invented lifecycle values", () => {
    expect(() =>
      adaptComplaintSummary(summaryPayload({ category: "INVENTED" })),
    ).toThrow("Invalid category");
  });
  it("rejects list payloads that still expose full description", () => {
    expect(() =>
      adaptComplaintSummary({
        ...summaryPayload(),
        description: "full private text",
        descriptionSnippet: undefined,
      }),
    ).toThrow("Invalid descriptionSnippet");
  });

  it("adapts bounded zero-based pages", () => {
    const page = adaptComplaintQueuePage({
      content: [summaryPayload({ subject: "Service" })],
      page: 0,
      size: 25,
      totalElements: 1,
      totalPages: 1,
    });
    expect(page.complaints).toHaveLength(1);
  });
  it("separates permissions and keys every scope", () => {
    expect(complaintAccess(new Set([Permission.ComplaintRead]))).toEqual({
      mayRead: true,
      mayManage: false,
    });
    expect(complaintsQueryKey(scope)).toEqual([
      "complaints",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
    ]);
  });
  it("renders bilingual metadata", () => {
    const { rerender } = render(<ComplaintsPage locale="en" scope={scope} />);
    expect(screen.getByRole("heading", { name: "Complaints" })).toBeVisible();
    rerender(<ComplaintsPage locale="ar" scope={scope} />);
    expect(screen.getByRole("heading", { name: "الشكاوى" })).toBeVisible();
  });

  it("defines sensitive-data and display policies", () => {
    expect(complaintPrivacyPolicy).toEqual({
      persistentCacheAllowed: false,
      urlPayloadsAllowed: false,
      logPayloadsAllowed: false,
      analyticsPayloadsAllowed: false,
      screenshotsOrFixturesMayContainRealData: false,
      clearOnLogoutOrScopeChange: true,
    });
    expect(complaintDisplayPolicy).toEqual({
      timeZone: "Asia/Riyadh",
      bidiIsolation: true,
      currency: "not-applicable-no-money-field",
    });
  });

  it.each([
    ["loading", "Loading complaints", "status", "true"],
    ["empty", "No complaints", "status", null],
    ["filtered-empty", "No matching complaints", "status", null],
    ["permission-limited", "Complaint access is unavailable", "status", null],
    ["validation", "The request could not be validated", "alert", null],
    ["conflict", "The complaint changed on the server", "alert", null],
    ["rate-limited", "Too many requests", "alert", null],
    ["integration-error", "Complaint service is unavailable", "alert", null],
    ["offline", "You are offline", "alert", null],
    ["disabled", "Complaint management is unavailable", "status", null],
    ["submitting", "Submitting request", "status", "true"],
    ["not-found", "Page unavailable", "alert", null],
  ] as const)("renders the %s state", (kind, text, role, busy) => {
    render(<ComplaintsPage locale="en" scope={scope} state={{ kind }} />);
    const region = screen.getByRole(role);
    expect(region).toHaveTextContent(text);
    if (busy) expect(region).toHaveAttribute("aria-busy", busy);
  });

  it("keeps the queue focused and exposes an expandable filter panel", () => {
    render(
      <ComplaintsPage locale="en" scope={scope} state={{ kind: "empty" }} />,
    );
    expect(screen.queryByText(/Complaint details will appear/u)).toBeNull();
    const toggle = screen.getByRole("button", { name: /^Filter complaints/u });
    expect(toggle).toHaveAttribute("aria-expanded", "false");
    fireEvent.click(toggle);
    expect(toggle).toHaveAttribute("aria-expanded", "true");
    expect(screen.getByLabelText("Created from")).toBeVisible();
    expect(screen.getByLabelText("Status")).toHaveValue("OPERATIONAL");
    expect(screen.getByRole("option", { name: "Operational" })).toBeVisible();
    expect(
      screen.queryByText(/contract and permission are approved/u),
    ).toBeNull();
  });

  it("renders a backend-shaped success item with snippet, priority, assignee, bidi and Riyadh time", () => {
    const complaint = adaptComplaintSummary(
      summaryPayload({
        subject: "شكوى order ABC-123",
        descriptionSnippet: "Masked queue snippet",
        assignedTo: id,
      }),
    );
    const { container } = render(
      <ComplaintsPage
        locale="en"
        scope={scope}
        state={{ kind: "success", complaints: [complaint] }}
      />,
    );
    expect(screen.getByText("شكوى order ABC-123").tagName).toBe("BDI");
    expect(screen.getByText("Masked queue snippet")).toBeVisible();
    expect(screen.getByText("HIGH")).toBeVisible();
    expect(container.querySelector(".complaints-hero")).toBeVisible();
    expect(container.querySelector(".complaints-list > li")).toBeVisible();
    expect(container.querySelector("time")).toHaveAttribute(
      "datetime",
      "2026-07-30T10:00:00Z",
    );
    expect(container).not.toHaveTextContent(
      "The package and meal were damaged",
    );
  });

  it("applies server-backed date, status, category, customer and assignee filters", () => {
    const onApplyFilters = vi.fn();
    render(
      <ComplaintsPage
        locale="en"
        onApplyFilters={onApplyFilters}
        scope={scope}
        state={{ kind: "empty" }}
      />,
    );
    fireEvent.click(
      screen.getByRole("button", { name: /^Filter complaints/u }),
    );
    fireEvent.change(screen.getByLabelText("Status"), {
      target: { value: "IN_REVIEW" },
    });
    fireEvent.change(screen.getByLabelText("Category"), {
      target: { value: "DELIVERY" },
    });
    fireEvent.change(screen.getByLabelText("Created from"), {
      target: { value: "2026-07-01" },
    });
    fireEvent.change(screen.getByLabelText("Created to"), {
      target: { value: "2026-07-31" },
    });
    fireEvent.change(screen.getByLabelText("Customer ID"), {
      target: { value: id },
    });
    fireEvent.change(screen.getByLabelText("Assignee ID"), {
      target: { value: fileId },
    });
    fireEvent.click(screen.getByRole("button", { name: "Apply filters" }));
    expect(onApplyFilters).toHaveBeenCalledWith(
      expect.objectContaining({
        status: "IN_REVIEW",
        category: "DELIVERY",
        createdFrom: "2026-07-01",
        createdTo: "2026-07-31",
        customerId: id,
        assignedTo: fileId,
        page: 0,
      }),
    );
  });

  it("shows complaint text, ordered thread, history, and scanned attachments", () => {
    const openAttachment = vi.fn().mockResolvedValue(undefined);
    const detail = adaptComplaintDetail(detailPayload());
    const { container } = render(
      <ComplaintsPage
        locale="en"
        scope={scope}
        view="detail"
        selected={detail}
        onOpenAttachment={openAttachment}
      />,
    );
    expect(screen.getByText("The package and meal were damaged")).toBeVisible();
    expect(screen.getByText("Amina Customer")).toBeVisible();
    expect(screen.getByText("amina@example.test")).toBeVisible();
    expect(screen.getByText("+966500000001")).toBeVisible();
    expect(screen.queryByText("Module status")).not.toBeInTheDocument();
    expect(screen.getByText("We are reviewing this")).toBeVisible();
    expect(screen.getByText("Internal staff note")).toBeVisible();
    expect(screen.getByText("Customer-visible")).toBeVisible();
    expect(screen.getByText("Staff only")).toBeVisible();
    expect(screen.getByText("OPEN → IN_REVIEW")).toBeVisible();
    expect(screen.getByText("evidence.webp")).toBeVisible();
    expect(container.querySelector(".complaint-detail")).toBeVisible();
    expect(
      container.querySelectorAll(".complaint-detail-section"),
    ).toHaveLength(4);
    fireEvent.click(screen.getByRole("button", { name: "Open attachment" }));
    expect(openAttachment).toHaveBeenCalledWith(id);
  });

  it("hides download for attachments that are not scan-clean", () => {
    const openAttachment = vi.fn().mockResolvedValue(undefined);
    const detail = adaptComplaintDetail(
      detailPayload({
        attachments: [
          {
            id,
            fileAssetId: fileId,
            filename: "pending.webp",
            contentType: "image/webp",
            sizeBytes: 1536,
            createdAt: "2026-07-30T10:01:00Z",
            scanStatus: "PENDING",
            fileStatus: "PENDING",
            downloadable: false,
          },
        ],
      }),
    );
    render(
      <ComplaintsPage
        locale="en"
        scope={scope}
        view="detail"
        selected={detail}
        onOpenAttachment={openAttachment}
      />,
    );
    expect(
      screen.queryByRole("button", { name: "Open attachment" }),
    ).toBeNull();
    expect(screen.getByText("Scan not clean")).toBeVisible();
  });

  it("renders only server-returned actions through shared dialogs", async () => {
    const { requestConfirmation, requestTextInput } =
      await import("@shared/ui/confirmation-flow");
    const onMutate = vi.fn().mockResolvedValue(undefined);
    const detail = adaptComplaintDetail(
      detailPayload({
        status: "RESOLVED",
        priority: "LOW",
        validActions: ["CLOSE", "REOPEN"],
        messages: [],
        statusHistory: [],
        attachments: [],
      }),
    );
    render(
      <ComplaintsPage
        locale="en"
        scope={scope}
        view="detail"
        selected={detail}
        canManage
        onMutate={onMutate}
      />,
    );
    expect(
      screen.getByRole("button", { name: "Approved reopen" }),
    ).toBeVisible();
    expect(screen.getByRole("button", { name: "Close" })).toBeVisible();
    expect(
      screen.queryByRole("button", { name: "Reply to customer" }),
    ).toBeNull();
    fireEvent.click(screen.getByRole("button", { name: "Approved reopen" }));
    expect(requestConfirmation).toHaveBeenCalled();
    expect(requestTextInput).not.toHaveBeenCalled();
  });

  it("configures polished, purpose-specific reply, note, and assignment forms", async () => {
    const { requestTextInput } = await import("@shared/ui/confirmation-flow");
    vi.mocked(requestTextInput).mockClear();
    const onMutate = vi.fn().mockResolvedValue(undefined);
    render(
      <ComplaintsPage
        locale="en"
        scope={scope}
        view="detail"
        selected={adaptComplaintDetail(detailPayload())}
        canManage
        onMutate={onMutate}
      />,
    );

    fireEvent.click(screen.getByRole("button", { name: "Reply to customer" }));
    await waitFor(() => {
      expect(requestTextInput).toHaveBeenCalledTimes(1);
    });
    expect(requestTextInput).toHaveBeenLastCalledWith(
      expect.objectContaining({
        tone: "customer",
        kind: "multiline",
        maximumLength: 4000,
        submitLabel: "Review reply",
      }),
    );

    fireEvent.click(screen.getByRole("button", { name: "Internal note" }));
    await waitFor(() => {
      expect(requestTextInput).toHaveBeenCalledTimes(2);
    });
    expect(requestTextInput).toHaveBeenLastCalledWith(
      expect.objectContaining({
        tone: "internal",
        kind: "multiline",
        submitLabel: "Review note",
      }),
    );

    fireEvent.click(screen.getByRole("button", { name: "Assign" }));
    await waitFor(() => {
      expect(requestTextInput).toHaveBeenCalledTimes(3);
    });
    expect(requestTextInput).toHaveBeenLastCalledWith(
      expect.objectContaining({
        tone: "assignment",
        kind: "single-line",
        inputDirection: "ltr",
        submitLabel: "Review assignment",
      }),
    );
  });
});
