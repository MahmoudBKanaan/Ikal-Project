import { render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { resolveRoute } from "../../routes/route-config";
import {
  adaptAdvances,
  adaptEos,
  adaptPayrollRun,
  adaptPayrollRuns,
  adaptSalaryProfiles,
} from "./model";
import { PayrollPage, type PayrollPageProps } from "./PayrollPage";
import { PayrollUnderDevelopmentPage } from "./PayrollUnderDevelopmentPage";

const maker = "11111111-1111-4111-8111-111111111111";
const checker = "22222222-2222-4222-8222-222222222222";
const run = (status = "SUBMITTED") =>
  adaptPayrollRun({
    id: "33333333-3333-4333-8333-333333333333",
    legalEntityId: "44444444-4444-4444-8444-444444444444",
    periodStart: "2026-08-01",
    periodEnd: "2026-08-31",
    currency: "SAR",
    status,
    grossTotal: "1010.2345",
    deductionTotal: "5.5555",
    netTotal: "1004.6790",
    preparedBy: maker,
    calculatedBy: maker,
    submittedBy: maker,
    approvedBy: status === "APPROVED" ? checker : null,
    postedBy: null,
    lines: [
      {
        id: "55555555-5555-4555-8555-555555555555",
        employeeId: "66666666-6666-4666-8666-666666666666",
        salaryProfileId: "77777777-7777-4777-8777-777777777777",
        earnings: "1010.2345",
        salaryDeductions: "2.2222",
        advanceDeductions: "3.3333",
        deductions: "5.5555",
        netAmount: "1004.6790",
      },
    ],
    accountingPosting: null,
  });
const props = (
  overrides: Partial<PayrollPageProps> = {},
): PayrollPageProps => ({
  locale: "en",
  view: "run-detail",
  data: run(),
  employeeId: null,
  canManage: true,
  canApprove: true,
  actorId: checker,
  submitting: false,
  onCreateSalary: vi.fn(),
  onCreateRun: vi.fn(),
  onRunAction: vi.fn(),
  onCreateAdvance: vi.fn(),
  onApproveAdvance: vi.fn(),
  onCalculateEos: vi.fn(),
  ...overrides,
});

describe("IFM-33 payroll", () => {
  it("marks payroll as under development without removing its routes", () => {
    render(<PayrollUnderDevelopmentPage locale="en" />);

    expect(screen.getByTestId("payroll-development-card")).toHaveTextContent(
      "Under Development",
    );
    expect(screen.getByText(/will be available soon/i)).toBeVisible();
    expect(resolveRoute("/payroll")).toBe("payroll-hub");
  });

  it("exposes dedicated salary, run detail, advance, and EOS routes", () => {
    expect(resolveRoute("/payroll")).toBe("payroll-hub");
    expect(
      resolveRoute("/payroll/runs/33333333-3333-4333-8333-333333333333"),
    ).toBe("payroll-run-detail");
    expect(resolveRoute("/payroll/advances")).toBe("payroll-advances");
    expect(resolveRoute("/payroll/eos")).toBe("payroll-eos");
    expect(
      resolveRoute("/hr/employees/66666666-6666-4666-8666-666666666666/salary"),
    ).toBe("salary-profile");
  });
  it("preserves exact decimals and advance components from the backend", () => {
    const value = run();
    expect(value.grossTotal).toBe("1010.2345");
    expect(value.lines[0]).toMatchObject({
      salaryDeductions: "2.2222",
      advanceDeductions: "3.3333",
      netAmount: "1004.6790",
    });
    const advance = adaptAdvances([
      {
        id: "1",
        employeeId: "2",
        amount: "1000.0000",
        currency: "SAR",
        reason: "Controlled",
        repaymentMonths: 3,
        scheduledInstallment: "333.3333",
        repaidAmount: "333.3333",
        remainingAmount: "666.6667",
        status: "APPROVED",
        requestedBy: maker,
        approvedBy: checker,
      },
    ])[0];
    expect(advance?.remainingAmount).toBe("666.6667");
  });
  it("adapts the bounded payroll page returned at runtime", () => {
    const runs = adaptPayrollRuns({
      content: [run()],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
    });
    expect(runs).toHaveLength(1);
    expect(runs[0]).toMatchObject({
      id: "33333333-3333-4333-8333-333333333333",
      status: "SUBMITTED",
    });
  });
  it("disables approval when checker is one of the makers", () => {
    const { rerender } = render(<PayrollPage {...props({ actorId: maker })} />);
    expect(screen.getByRole("button", { name: "Approve" })).toBeDisabled();
    rerender(<PayrollPage {...props({ actorId: checker })} />);
    expect(screen.getByRole("button", { name: "Approve" })).toBeEnabled();
  });
  it("shows immutable accounting correction and reversal guidance after posting", () => {
    const posted = adaptPayrollRun({
      ...run("APPROVED"),
      status: "POSTED",
      postedBy: checker,
      accountingPosting: {
        journalEntryId: "88888888-8888-4888-8888-888888888888",
        entryNumber: "PAYROLL-2026-08-31-33333333",
        status: "POSTED",
        totalDebit: "1010.2345",
        totalCredit: "1010.2345",
        correctionGuidance: "Never edit a posted payroll run.",
        reversalGuidance: "Create a reasoned journal reversal.",
      },
    });
    render(<PayrollPage {...props({ data: posted })} />);
    expect(
      screen.getByText(/Never edit a posted payroll run/),
    ).toBeInTheDocument();
    expect(screen.getByText(/reasoned journal reversal/)).toBeInTheDocument();
  });
  it("adapts salary and EOS simulations without client-side money calculation", () => {
    expect(
      adaptSalaryProfiles([
        {
          id: "1",
          employeeId: "2",
          currency: "SAR",
          baseSalary: "5000.0000",
          allowances: "0.0000",
          deductions: "0.0000",
          effectiveFrom: "2026-09-01",
          effectiveTo: null,
          status: "FUTURE",
        },
      ])[0]?.baseSalary,
    ).toBe("5000.0000");
    expect(
      adaptEos({
        employeeId: "2",
        salaryProfileId: "1",
        serviceStart: "2020-01-01",
        serviceEnd: "2026-01-01",
        serviceDays: 2192,
        baseSalary: "10000.0000",
        resultAmount: "35054.7945",
        currency: "SAR",
        productionLegalReviewRequired: true,
      }),
    ).toMatchObject({
      status: "SIMULATION",
      resultAmount: "35054.7945",
      productionLegalReviewRequired: true,
    });
  });
});
