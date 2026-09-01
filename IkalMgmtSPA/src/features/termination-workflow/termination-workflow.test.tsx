import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import { adaptTerminationCase } from "./api";
import { TerminationWorkflowPage } from "./TerminationWorkflowPage";
import {
  terminationWorkflowContract,
  terminationWorkflowPolicy,
} from "./model";

const termination = adaptTerminationCase({
  id: "00000000-0000-4000-8000-000000000001",
  employeeId: "00000000-0000-4000-8000-000000000002",
  reasonEn: "Contract ended",
  reasonAr: "انتهاء العقد",
  effectiveAt: "2026-08-24T10:00:00Z",
  accessTiming: "AT_EFFECTIVE_DATE",
  checklist: {
    assignmentsClosed: true,
    documentsReviewed: true,
    assetsReturned: true,
    openRequestsResolved: true,
  },
  finalCalculationAmount: "12500.0000",
  finalCalculationCurrency: "SAR",
  revocationStatus: "SCHEDULED",
  revokedSessions: 0,
  status: "APPROVED",
  requestedBy: "00000000-0000-4000-8000-000000000003",
  approvedBy: "00000000-0000-4000-8000-000000000004",
  approvedAt: "2026-08-23T10:00:00Z",
});

const base = {
  locale: "en" as const,
  cases: [termination],
  employees: [],
  loading: false,
  submitting: false,
  error: null,
  onApprove: vi.fn(async () => undefined),
  onExecute: vi.fn(async () => undefined),
  onSubmitCreate: vi.fn(async () => undefined),
};

describe("IFM-35 termination workflow", () => {
  it("publishes dedicated queue/detail/create/approve/execute operations", () => {
    expect(terminationWorkflowContract.queue).toBe(
      "GET /api/v1/hr/terminations",
    );
    expect(terminationWorkflowContract.execute).toBe(
      "POST /api/v1/hr/terminations/{id}/execute",
    );
    expect(terminationWorkflowPolicy).toMatchObject({
      makerChecker: true,
      immediateRevocationOnApproval: true,
      scheduledRevocationOnExecution: true,
    });
  });
  it("renders server final calculation and scheduled revocation state", () => {
    render(
      <MemoryRouter>
        <TerminationWorkflowPage {...base} view="detail" />
      </MemoryRouter>,
    );
    expect(screen.getByText(/SAR\s12,500\.00/)).toBeInTheDocument();
    expect(screen.getByText(/SCHEDULED/)).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Execute" })).toBeInTheDocument();
  });
  it("uses an authoritative employee selector and complete checklist on create", () => {
    render(
      <MemoryRouter>
        <TerminationWorkflowPage
          {...base}
          view="create"
          cases={[]}
          employees={[{ id: termination.employeeId, label: "Employee One" }]}
        />
      </MemoryRouter>,
    );
    expect(
      screen.getByRole("combobox", { name: "Employee" }),
    ).toHaveTextContent("Employee One");
    expect(screen.getAllByRole("checkbox")).toHaveLength(4);
    expect(
      screen.getByText(/server calculates the final amount/i),
    ).toBeInTheDocument();
  });
});
