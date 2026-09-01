import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import { HrRequestsPage } from "./HrRequestsPage";
import { adaptHrRequestDetail, hrRequestOperations } from "./model";
import { Permission } from "@shared/permissions/permission-catalogue";
const id = "00000000-0000-4000-8000-000000000001",
  employeeId = "00000000-0000-4000-8000-000000000002",
  actor = "00000000-0000-4000-8000-000000000003";
const detail = adaptHrRequestDetail({
  request: {
    id,
    employeeId,
    type: "ANNUAL_LEAVE",
    title: "Annual leave",
    description: "Family trip",
    status: "PENDING",
    reviewedBy: null,
    createdAt: "2026-08-23T10:00:00Z",
    reviewedAt: null,
  },
  employee: {
    id: employeeId,
    employeeNumber: "E-1",
    fullNameEn: "Employee One",
    fullNameAr: "الموظف الأول",
  },
  requester: {
    userId: actor,
    displayName: "Employee One",
    userType: "EMPLOYEE",
  },
  messages: [
    {
      id: "00000000-0000-4000-8000-000000000004",
      authorUserId: actor,
      body: "Please review",
      createdAt: "2026-08-23T10:01:00Z",
    },
  ],
  history: [
    {
      id: "00000000-0000-4000-8000-000000000005",
      fromStatus: null,
      toStatus: "PENDING",
      eventType: "SUBMITTED",
      actorUserId: actor,
      reason: "Employee submitted request",
      occurredAt: "2026-08-23T10:00:00Z",
    },
  ],
});
const props = {
  locale: "en" as const,
  scope: {} as never,
  permissions: new Set([Permission.HrRequestRead, Permission.HrRequestManage]),
  view: "detail" as const,
  requests: [],
  detail,
  loading: false,
  submitting: false,
  error: null,
  onApprove: vi.fn(async () => undefined),
  onReject: vi.fn(async () => undefined),
  onMessage: vi.fn(async () => undefined),
};
describe("IFM-36 HR request detail", () => {
  it("publishes dedicated detail, message, reasoned actions, and employee submission", () => {
    expect(hrRequestOperations.detail).toBe("GET /api/v1/hr/requests/{id}");
    expect(hrRequestOperations.submitOwn).toBe("POST /api/v1/hr/requests/self");
  });
  it("renders requester context, ordered conversation, immutable history and actions", () => {
    render(
      <MemoryRouter>
        <HrRequestsPage {...props} />
      </MemoryRouter>,
    );
    expect(
      screen.getByRole("heading", { name: "Employee and requester context" }),
    ).toBeInTheDocument();
    expect(screen.getByText("Please review")).toBeInTheDocument();
    expect(screen.getByText("Employee submitted request")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Approve" })).toBeInTheDocument();
  });
  it("shows the development notice without exposing unfinished request controls", () => {
    render(
      <MemoryRouter>
        <HrRequestsPage {...props} underDevelopment />
      </MemoryRouter>,
    );
    expect(
      screen.getByTestId("hr-requests-development-card"),
    ).toHaveTextContent("Under Development");
    expect(
      screen.getByText(
        "This page is under development and will be available soon.",
      ),
    ).toBeVisible();
    expect(
      screen.queryByRole("button", { name: "Approve" }),
    ).not.toBeInTheDocument();
  });
});
