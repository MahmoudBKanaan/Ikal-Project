import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { ComplaintsPage } from "./ComplaintsPage";
import {
  adaptComplaintSummary,
  adaptComplaintQueuePage,
  complaintAccess,
  complaintDisplayPolicy,
  complaintPrivacyPolicy,
  complaintsQueryKey,
} from "./model";
const id = "00000000-0000-4000-8000-000000000001";
const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;
describe("Complaints contract foundation", () => {
  it("adapts the implemented response", () => {
    expect(
      adaptComplaintSummary({
        id,
        customerId: null,
        orderId: id,
        brandId: id,
        category: "SERVICE",
        subject: "الخدمة",
        description: "تفاصيل",
        status: "OPEN",
        assignedTo: null,
        createdAt: "2026-07-30T10:00:00Z",
        closedAt: null,
      }),
    ).toMatchObject({ id, category: "SERVICE", status: "OPEN" });
  });
  it("rejects invented lifecycle values", () => {
    expect(() =>
      adaptComplaintSummary({
        id,
        customerId: null,
        orderId: null,
        brandId: id,
        category: "INVENTED",
        subject: "x",
        description: "x",
        status: "OPEN",
        assignedTo: null,
        createdAt: "2026-07-30T10:00:00Z",
        closedAt: null,
      }),
    ).toThrow("Invalid category");
  });

  it("adapts bounded zero-based pages", () => {
    const page = adaptComplaintQueuePage({
      content: [
        {
          id,
          customerId: null,
          orderId: null,
          brandId: id,
          category: "SERVICE",
          subject: "Service",
          description: "Private",
          status: "OPEN",
          assignedTo: null,
          createdAt: "2026-07-30T10:00:00Z",
          closedAt: null,
        },
      ],
      page: 0,
      size: 25,
      totalElements: 1,
      totalPages: 1,
    });
    expect(page.complaints).toHaveLength(1);
  });
  it("separates permissions and keys every scope", () => {
    expect(complaintAccess(new Set(["complaint.read"]))).toEqual({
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

  it("renders a backend-shaped success item with bidi and Riyadh time", () => {
    const complaint = adaptComplaintSummary({
      id,
      customerId: null,
      orderId: id,
      brandId: id,
      category: "SERVICE",
      subject: "شكوى order ABC-123",
      description: "تفاصيل",
      status: "OPEN",
      assignedTo: null,
      createdAt: "2026-07-30T10:00:00Z",
      closedAt: null,
    });
    const { container } = render(
      <ComplaintsPage
        locale="en"
        scope={scope}
        state={{ kind: "success", complaints: [complaint] }}
      />,
    );
    expect(screen.getByText("شكوى order ABC-123").tagName).toBe("BDI");
    expect(container.querySelector("time")).toHaveAttribute(
      "datetime",
      "2026-07-30T10:00:00Z",
    );
    expect(container).not.toHaveTextContent("تفاصيل");
  });
});
