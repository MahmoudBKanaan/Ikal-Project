import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";

export type AccessTiming = "IMMEDIATE" | "AT_EFFECTIVE_DATE";
export type TerminationStatus = "DRAFT" | "APPROVED" | "EXECUTED" | "CANCELLED";
export interface TerminationChecklistInput {
  readonly assignmentsClosed: boolean;
  readonly documentsReviewed: boolean;
  readonly assetsReturned: boolean;
  readonly openRequestsResolved: boolean;
}
export interface TerminationCase {
  readonly id: string;
  readonly employeeId: string;
  readonly reasonEn: string;
  readonly reasonAr: string;
  readonly effectiveAt: string;
  readonly accessTiming: AccessTiming;
  readonly checklist: TerminationChecklistInput;
  readonly finalCalculationAmount: string;
  readonly finalCalculationCurrency: string;
  readonly revocationStatus: string;
  readonly revokedSessions: number;
  readonly revokedAt: string | null;
  readonly status: TerminationStatus;
  readonly requestedBy: string | null;
  readonly approvedBy: string | null;
  readonly approvedAt: string | null;
  readonly executedBy: string | null;
  readonly executedAt: string | null;
}
export interface EmployeeOption {
  readonly id: string;
  readonly label: string;
}

const object = (value: unknown): Record<string, unknown> =>
  typeof value === "object" && value !== null
    ? (value as Record<string, unknown>)
    : {};
const text = (value: unknown, field: string): string => {
  if (typeof value !== "string" || value === "")
    throw new Error(`Invalid ${field}`);
  return value;
};
const nullableText = (value: unknown): string | null =>
  typeof value === "string" ? value : null;

export function adaptTerminationCase(value: unknown): TerminationCase {
  const data = object(value);
  const checklist = object(data["checklist"]);
  return {
    id: text(data["id"], "termination.id"),
    employeeId: text(data["employeeId"], "termination.employeeId"),
    reasonEn: text(data["reasonEn"], "termination.reasonEn"),
    reasonAr: text(data["reasonAr"], "termination.reasonAr"),
    effectiveAt: text(data["effectiveAt"], "termination.effectiveAt"),
    accessTiming:
      data["accessTiming"] === "IMMEDIATE" ? "IMMEDIATE" : "AT_EFFECTIVE_DATE",
    checklist: {
      assignmentsClosed: checklist["assignmentsClosed"] === true,
      documentsReviewed: checklist["documentsReviewed"] === true,
      assetsReturned: checklist["assetsReturned"] === true,
      openRequestsResolved: checklist["openRequestsResolved"] === true,
    },
    finalCalculationAmount: toText(data["finalCalculationAmount"], "0.0000"),
    finalCalculationCurrency: text(
      data["finalCalculationCurrency"],
      "termination.currency",
    ),
    revocationStatus: text(
      data["revocationStatus"],
      "termination.revocationStatus",
    ),
    revokedSessions:
      typeof data["revokedSessions"] === "number" ? data["revokedSessions"] : 0,
    revokedAt: nullableText(data["revokedAt"]),
    status: text(data["status"], "termination.status") as TerminationStatus,
    requestedBy: nullableText(data["requestedBy"]),
    approvedBy: nullableText(data["approvedBy"]),
    approvedAt: nullableText(data["approvedAt"]),
    executedBy: nullableText(data["executedBy"]),
    executedAt: nullableText(data["executedAt"]),
  };
}

export async function loadTerminations(
  locale: ApiLocale,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "hr.terminations.list",
      path: generatedOperationPath("listTerminationCases"),
      locale,
      parseData: (value) =>
        (Array.isArray(value) ? value : []).map(adaptTerminationCase),
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}
export async function loadTermination(
  locale: ApiLocale,
  id: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "hr.terminations.detail",
      path: generatedOperationPath("getTerminationCase", { path: { id } }),
      locale,
      parseData: adaptTerminationCase,
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}
export async function loadEmployeeOptions(
  locale: ApiLocale,
  signal?: AbortSignal,
) {
  const query = new URLSearchParams({
    page: "0",
    size: "100",
    status: "ACTIVE",
  });
  return (
    await apiRequest({
      operationKey: "hr.employees.selector",
      path: generatedOperationPath("searchEmployees", { query }),
      locale,
      parseData: (value) => {
        const page = object(value);
        const content = Array.isArray(page["content"]) ? page["content"] : [];
        return content.map((item) => {
          const data = object(item);
          return {
            id: text(data["id"], "employee.id"),
            label: text(
              data["fullNameEn"] ?? data["employeeNumber"],
              "employee.label",
            ),
          };
        });
      },
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}
export async function createTermination(
  locale: ApiLocale,
  command: {
    employeeId: string;
    reasonEn: string;
    reasonAr: string;
    effectiveAt: string;
    accessTiming: AccessTiming;
    checklist: TerminationChecklistInput;
  },
) {
  return (
    await apiRequest({
      operationKey: "hr.terminations.create",
      path: generatedOperationPath("createTerminationCase"),
      locale,
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(command),
      parseData: adaptTerminationCase,
      retryMode: "none",
      idempotencyKey: crypto.randomUUID(),
    })
  ).data;
}
async function transition(
  locale: ApiLocale,
  operation: "approveTerminationCase" | "executeTerminationCase",
  id: string,
) {
  return (
    await apiRequest({
      operationKey: `hr.terminations.${operation}`,
      path: generatedOperationPath(operation, { path: { id } }),
      locale,
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({}),
      parseData: adaptTerminationCase,
      retryMode: "none",
      idempotencyKey: crypto.randomUUID(),
    })
  ).data;
}
export const approveTermination = (locale: ApiLocale, id: string) =>
  transition(locale, "approveTerminationCase", id);
export const executeTermination = (locale: ApiLocale, id: string) =>
  transition(locale, "executeTerminationCase", id);
import { toText } from "@shared/api/adapters/value-coercion";
