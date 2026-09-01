import { fireEvent, render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import { Permission } from "@shared/permissions/permission-catalogue";
import { HireWorkflowPage } from "./HireWorkflowPage";
import {
  actionIsExecutable,
  adaptHireCase,
  adaptHireCaseList,
  hireWorkflowAccess,
  hireWorkflowContract,
  hireWorkflowProgressPolicy,
  hireWorkflowQueryKey,
  type HireCase,
} from "./model";

const id = "00000000-0000-4000-8000-000000000001";
const applicationId = "00000000-0000-4000-8000-000000000002";
const ownerId = "00000000-0000-4000-8000-000000000003";
const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;
const access = {
  mayEnter: true,
  mayAcceptApplication: true,
  mayProvisionAccount: true,
  mayAssignScope: true,
  mayRegisterDocuments: true,
};

function onboarding(overrides: Partial<HireCase> = {}): HireCase {
  return adaptHireCase({
    id,
    applicationId,
    employeeId: null,
    ownerUserId: ownerId,
    nameEn: "Test applicant",
    nameAr: "متقدم اختبار",
    notes: null,
    status: "DRAFT",
    applicationAccepted: false,
    documentsVerified: false,
    accessProvisioned: false,
    activatedAt: null,
    allowedActions: ["ACCEPT_APPLICATION", "CANCEL"],
    checklist: [
      {
        key: "APPLICATION_ACCEPTANCE",
        owner: "RECRUITMENT",
        status: "PENDING",
      },
      { key: "EMPLOYEE_IDENTITY", owner: "HR", status: "PENDING" },
    ],
    ...overrides,
  });
}

describe("IFM-34 onboarding", () => {
  it("uses canonical queue/detail/create/orchestration operations and server authority", () => {
    expect(hireWorkflowContract).toMatchObject({
      actionAuthority: "server-response-allowedActions",
      checklistAuthority: "server-response-with-owner",
    });
    expect(hireWorkflowProgressPolicy).toMatchObject({
      retryKey: "stable-per-case-action-until-success",
      partialFailure: "resume-same-employee",
      duplicateCreation: "receipt-plus-existing-resource-detection",
    });
  });

  it("strictly adapts server allowed actions and checklist ownership", () => {
    const item = onboarding();
    expect(item).toMatchObject({
      applicationAccepted: false,
      allowedActions: ["ACCEPT_APPLICATION", "CANCEL"],
    });
    expect(item.checklist).toHaveLength(2);
    expect(item.checklist[0]).toMatchObject({
      owner: "RECRUITMENT",
      status: "PENDING",
    });
    expect(() =>
      onboarding({ allowedActions: ["INVENTED" as never] }),
    ).toThrow();
  });

  it("loads the queue from the backend pagination envelope", () => {
    const item = onboarding();

    expect(
      adaptHireCaseList({
        content: [item],
        page: 0,
        size: 20,
        totalElements: 1,
        totalPages: 1,
        first: true,
        last: true,
        empty: false,
        hasNext: false,
        hasPrevious: false,
      }),
    ).toEqual([item]);
  });

  it("intersects server actions with separately permissioned applicant acceptance", () => {
    const item = onboarding();
    expect(
      actionIsExecutable(
        item,
        "ACCEPT_APPLICATION",
        new Set([Permission.HrEmployeeManage]),
      ),
    ).toBe(false);
    expect(
      actionIsExecutable(
        item,
        "ACCEPT_APPLICATION",
        new Set([
          Permission.HrEmployeeManage,
          Permission.RecruitmentApplicationManage,
        ]),
      ),
    ).toBe(true);
    expect(
      actionIsExecutable(item, "START", new Set([Permission.HrEmployeeManage])),
    ).toBe(false);
  });

  it("keys route, five scopes, case, and access signature", () => {
    expect(hireWorkflowQueryKey(scope, "detail", id, "session-v2")).toEqual([
      "hr",
      "onboarding",
      "detail",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
      id,
      "session-v2",
    ]);
  });

  it("renders queue links under the canonical area", () => {
    render(
      <MemoryRouter>
        <HireWorkflowPage
          access={access}
          locale="en"
          scope={scope}
          state={{ kind: "queue", cases: [onboarding()] }}
        />
      </MemoryRouter>,
    );
    expect(
      screen.getByRole("heading", { name: "Onboarding queue" }),
    ).toBeVisible();
    expect(
      screen.getByRole("link", { name: "Test applicant" }),
    ).toHaveAttribute("href", `/hr/onboarding/${id}`);
  });

  it("shows the development notice while preserving onboarding navigation", () => {
    render(
      <MemoryRouter>
        <HireWorkflowPage
          access={access}
          locale="en"
          scope={scope}
          state={{ kind: "queue", cases: [onboarding()] }}
          underDevelopment
        />
      </MemoryRouter>,
    );
    expect(
      screen.getByTestId("hire-workflow-development-card"),
    ).toHaveTextContent("Under Development");
    expect(
      screen.getByText(
        "This page is under development and will be available soon.",
      ),
    ).toBeVisible();
    expect(screen.getByRole("link", { name: "Queue" })).toHaveAttribute(
      "href",
      "/hr/onboarding",
    );
    expect(screen.getByRole("link", { name: "Create case" })).toHaveAttribute(
      "href",
      "/hr/onboarding/new",
    );
    expect(
      screen.queryByRole("heading", { name: "Onboarding queue" }),
    ).not.toBeInTheDocument();
  });

  it("renders checklist owners and only server-returned actions", () => {
    const onRunAction = vi.fn().mockResolvedValue(undefined);
    render(
      <MemoryRouter>
        <HireWorkflowPage
          access={access}
          locale="en"
          scope={scope}
          state={{ kind: "detail", item: onboarding(), orchestration: null }}
          onRunAction={onRunAction}
        />
      </MemoryRouter>,
    );
    expect(screen.getByText("RECRUITMENT")).toBeVisible();
    expect(
      screen.getByRole("button", { name: "Accept applicant" }),
    ).toBeEnabled();
    expect(
      screen.queryByRole("button", { name: "Start onboarding" }),
    ).not.toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Accept applicant" }));
    expect(onRunAction).toHaveBeenCalledWith(
      expect.objectContaining({ id }),
      "ACCEPT_APPLICATION",
    );
  });

  it("renders every partial orchestration step and retry acknowledgement", () => {
    render(
      <MemoryRouter>
        <HireWorkflowPage
          access={access}
          locale="en"
          scope={scope}
          state={{
            kind: "detail",
            item: onboarding({
              status: "IN_PROGRESS",
              applicationAccepted: true,
              allowedActions: ["CREATE_EMPLOYEE", "CANCEL"],
            }),
            orchestration: {
              status: "PARTIAL",
              employeeId: id,
              userId: null,
              assignmentId: null,
              recoverable: true,
              steps: [
                {
                  id: "IDENTITY",
                  status: "COMPLETED",
                  resourceId: id,
                  errorCode: null,
                },
                {
                  id: "ACCOUNT",
                  status: "COMPENSATED",
                  resourceId: null,
                  errorCode: "integration-error",
                },
                {
                  id: "ROLES",
                  status: "BLOCKED",
                  resourceId: null,
                  errorCode: "account-missing",
                },
              ],
            },
          }}
        />
      </MemoryRouter>,
    );
    expect(screen.getByText(/Retry available/u)).toBeVisible();
    expect(screen.getByText("COMPENSATED")).toBeVisible();
    expect(screen.getByText("BLOCKED")).toBeVisible();
  });

  it("derives independent provisioning capabilities", () => {
    expect(
      hireWorkflowAccess(
        new Set([
          Permission.HrEmployeeManage,
          Permission.SecurityUserManage,
          Permission.SecurityScopeManage,
          Permission.HrEmployeeSensitiveUpdate,
        ]),
      ),
    ).toEqual({
      mayEnter: true,
      mayAcceptApplication: false,
      mayProvisionAccount: true,
      mayAssignScope: true,
      mayRegisterDocuments: true,
    });
  });
});
