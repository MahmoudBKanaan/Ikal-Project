import { ApiContractError } from "@shared/api/contracts/api-response";
import type { CurrentScope } from "@shared/scope/current-scope";

export type PayrollView = "runs" | "run-detail" | "salary" | "advances" | "eos";
export interface SalaryProfile {
  readonly id: string;
  readonly employeeId: string;
  readonly currency: string;
  readonly baseSalary: string;
  readonly allowances: string;
  readonly deductions: string;
  readonly effectiveFrom: string;
  readonly effectiveTo: string | null;
  readonly status: string;
}
export interface PayrollLine {
  readonly id: string;
  readonly employeeId: string;
  readonly salaryProfileId: string;
  readonly earnings: string;
  readonly salaryDeductions: string;
  readonly advanceDeductions: string;
  readonly deductions: string;
  readonly netAmount: string;
}
export interface AccountingPosting {
  readonly journalEntryId: string;
  readonly entryNumber: string;
  readonly status: string;
  readonly totalDebit: string;
  readonly totalCredit: string;
  readonly correctionGuidance: string;
  readonly reversalGuidance: string;
}
export interface PayrollRun {
  readonly id: string;
  readonly legalEntityId: string;
  readonly periodStart: string;
  readonly periodEnd: string;
  readonly currency: string;
  readonly status: string;
  readonly grossTotal: string;
  readonly deductionTotal: string;
  readonly netTotal: string;
  readonly preparedBy: string;
  readonly calculatedBy: string | null;
  readonly submittedBy: string | null;
  readonly approvedBy: string | null;
  readonly postedBy: string | null;
  readonly lines: readonly PayrollLine[];
  readonly accountingPosting: AccountingPosting | null;
}
export interface Advance {
  readonly id: string;
  readonly employeeId: string;
  readonly amount: string;
  readonly currency: string;
  readonly reason: string;
  readonly repaymentMonths: number;
  readonly scheduledInstallment: string;
  readonly repaidAmount: string;
  readonly remainingAmount: string;
  readonly status: string;
  readonly requestedBy: string;
  readonly approvedBy: string | null;
}
export interface EosCalculation {
  readonly id: string | null;
  readonly employeeId: string;
  readonly salaryProfileId: string;
  readonly serviceStart: string;
  readonly serviceEnd: string;
  readonly serviceDays: number;
  readonly baseSalary: string;
  readonly resultAmount: string;
  readonly currency: string;
  readonly status: string;
  readonly calculatedBy: string | null;
  readonly productionLegalReviewRequired: boolean;
}

const object = (v: unknown, n: string): Record<string, unknown> => {
  if (typeof v !== "object" || v === null || Array.isArray(v))
    throw new ApiContractError(n + " must be an object");
  return v as Record<string, unknown>;
};
const text = (v: unknown, n: string) => {
  if (typeof v !== "string" || v.length === 0)
    throw new ApiContractError(n + " must be text");
  return v;
};
const nullable = (v: unknown, n: string) => (v == null ? null : text(v, n));
const decimal = (v: unknown, n: string) =>
  typeof v === "number" && Number.isFinite(v) ? String(v) : text(v, n);
const number = (v: unknown, n: string) => {
  if (typeof v !== "number" || !Number.isFinite(v))
    throw new ApiContractError(n + " must be numeric");
  return v;
};
const list = <T>(
  v: unknown,
  n: string,
  adapt: (x: unknown) => T,
): readonly T[] => {
  if (!Array.isArray(v)) throw new ApiContractError(n + " must be an array");
  return Object.freeze(v.map(adapt));
};
const collection = <T>(
  v: unknown,
  n: string,
  adapt: (x: unknown) => T,
): readonly T[] => {
  if (Array.isArray(v)) return list(v, n, adapt);
  const page = object(v, n + " page");
  return list(page["content"], n, adapt);
};

export const adaptSalaryProfile = (v: unknown): SalaryProfile => {
  const d = object(v, "salary profile");
  return Object.freeze({
    id: text(d["id"], "id"),
    employeeId: text(d["employeeId"], "employeeId"),
    currency: text(d["currency"], "currency"),
    baseSalary: decimal(d["baseSalary"], "baseSalary"),
    allowances: decimal(d["allowances"], "allowances"),
    deductions: decimal(d["deductions"], "deductions"),
    effectiveFrom: text(d["effectiveFrom"], "effectiveFrom"),
    effectiveTo: nullable(d["effectiveTo"], "effectiveTo"),
    status: text(d["status"], "status"),
  });
};
export const adaptSalaryProfiles = (v: unknown) =>
  collection(v, "salary profiles", adaptSalaryProfile);
const adaptLine = (v: unknown): PayrollLine => {
  const d = object(v, "payroll line");
  return Object.freeze({
    id: text(d["id"], "id"),
    employeeId: text(d["employeeId"], "employeeId"),
    salaryProfileId: text(d["salaryProfileId"], "salaryProfileId"),
    earnings: decimal(d["earnings"], "earnings"),
    salaryDeductions: decimal(d["salaryDeductions"], "salaryDeductions"),
    advanceDeductions: decimal(d["advanceDeductions"], "advanceDeductions"),
    deductions: decimal(d["deductions"], "deductions"),
    netAmount: decimal(d["netAmount"], "netAmount"),
  });
};
const adaptPosting = (v: unknown): AccountingPosting => {
  const d = object(v, "accounting posting");
  return Object.freeze({
    journalEntryId: text(d["journalEntryId"], "journalEntryId"),
    entryNumber: text(d["entryNumber"], "entryNumber"),
    status: text(d["status"], "status"),
    totalDebit: decimal(d["totalDebit"], "totalDebit"),
    totalCredit: decimal(d["totalCredit"], "totalCredit"),
    correctionGuidance: text(d["correctionGuidance"], "correctionGuidance"),
    reversalGuidance: text(d["reversalGuidance"], "reversalGuidance"),
  });
};
export const adaptPayrollRun = (v: unknown): PayrollRun => {
  const d = object(v, "payroll run");
  return Object.freeze({
    id: text(d["id"], "id"),
    legalEntityId: text(d["legalEntityId"], "legalEntityId"),
    periodStart: text(d["periodStart"], "periodStart"),
    periodEnd: text(d["periodEnd"], "periodEnd"),
    currency: text(d["currency"], "currency"),
    status: text(d["status"], "status"),
    grossTotal: decimal(d["grossTotal"], "grossTotal"),
    deductionTotal: decimal(d["deductionTotal"], "deductionTotal"),
    netTotal: decimal(d["netTotal"], "netTotal"),
    preparedBy: text(d["preparedBy"], "preparedBy"),
    calculatedBy: nullable(d["calculatedBy"], "calculatedBy"),
    submittedBy: nullable(d["submittedBy"], "submittedBy"),
    approvedBy: nullable(d["approvedBy"], "approvedBy"),
    postedBy: nullable(d["postedBy"], "postedBy"),
    lines: list(d["lines"] ?? [], "lines", adaptLine),
    accountingPosting:
      d["accountingPosting"] == null
        ? null
        : adaptPosting(d["accountingPosting"]),
  });
};
export const adaptPayrollRuns = (v: unknown) =>
  collection(v, "payroll runs", adaptPayrollRun);
const adaptAdvance = (v: unknown): Advance => {
  const d = object(v, "advance");
  return Object.freeze({
    id: text(d["id"], "id"),
    employeeId: text(d["employeeId"], "employeeId"),
    amount: decimal(d["amount"], "amount"),
    currency: text(d["currency"], "currency"),
    reason: text(d["reason"], "reason"),
    repaymentMonths: number(d["repaymentMonths"], "repaymentMonths"),
    scheduledInstallment: decimal(
      d["scheduledInstallment"],
      "scheduledInstallment",
    ),
    repaidAmount: decimal(d["repaidAmount"], "repaidAmount"),
    remainingAmount: decimal(d["remainingAmount"], "remainingAmount"),
    status: text(d["status"], "status"),
    requestedBy: text(d["requestedBy"], "requestedBy"),
    approvedBy: nullable(d["approvedBy"], "approvedBy"),
  });
};
export const adaptAdvances = (v: unknown) =>
  collection(v, "advances", adaptAdvance);
export const adaptEos = (v: unknown): EosCalculation => {
  const d = object(v, "EOS calculation");
  return Object.freeze({
    id: nullable(d["id"], "id"),
    employeeId: text(d["employeeId"], "employeeId"),
    salaryProfileId: text(d["salaryProfileId"], "salaryProfileId"),
    serviceStart: text(d["serviceStart"], "serviceStart"),
    serviceEnd: text(d["serviceEnd"], "serviceEnd"),
    serviceDays: number(d["serviceDays"], "serviceDays"),
    baseSalary: decimal(d["baseSalary"], "baseSalary"),
    resultAmount: decimal(d["resultAmount"], "resultAmount"),
    currency: text(d["currency"], "currency"),
    status: d["status"] == null ? "SIMULATION" : text(d["status"], "status"),
    calculatedBy: nullable(d["calculatedBy"], "calculatedBy"),
    productionLegalReviewRequired: d["productionLegalReviewRequired"] !== false,
  });
};
export const adaptEosList = (v: unknown) =>
  collection(v, "EOS calculations", adaptEos);
export const payrollQueryKey = (
  scope: CurrentScope,
  view: PayrollView,
  id: string | null,
) =>
  Object.freeze([
    "payroll",
    view,
    id,
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
  ]);
