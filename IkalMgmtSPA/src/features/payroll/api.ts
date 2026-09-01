import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import {
  adaptAdvances,
  adaptEos,
  adaptEosList,
  adaptPayrollRun,
  adaptPayrollRuns,
  adaptSalaryProfile,
  adaptSalaryProfiles,
} from "./model";

const request = <T>(
  locale: ApiLocale,
  key: string,
  path: `/${string}`,
  parse: (v: unknown) => T,
  signal?: AbortSignal,
) =>
  apiRequest({
    operationKey: `payroll.${key}`,
    path,
    locale,
    parseData: parse,
    retryMode: "safe-read",
    ...(signal === undefined ? {} : { signal }),
  }).then((r) => r.data);
const mutate = <T>(
  locale: ApiLocale,
  key: string,
  path: `/${string}`,
  parse: (v: unknown) => T,
  body?: unknown,
  method = "POST",
) =>
  apiRequest({
    operationKey: `payroll.${key}`,
    path,
    locale,
    method,
    idempotencyKey: crypto.randomUUID(),
    headers: { "Content-Type": "application/json" },
    ...(body === undefined ? {} : { body: JSON.stringify(body) }),
    parseData: parse,
    retryMode: "none",
  }).then((r) => r.data);
export const loadSalaryProfiles = (l: ApiLocale, s?: AbortSignal) =>
  request(
    l,
    "salary.list",
    generatedOperationPath("searchSalaryProfiles"),
    adaptSalaryProfiles,
    s,
  );
export const saveSalaryProfile = (l: ApiLocale, body: unknown) =>
  mutate(
    l,
    "salary.create",
    generatedOperationPath("createSalaryProfile"),
    adaptSalaryProfile,
    body,
  );
export const loadPayrollRuns = (l: ApiLocale, s?: AbortSignal) =>
  request(
    l,
    "runs.list",
    generatedOperationPath("searchPayrollRuns"),
    adaptPayrollRuns,
    s,
  );
export const loadPayrollRun = (l: ApiLocale, id: string, s?: AbortSignal) =>
  request(
    l,
    "runs.detail",
    generatedOperationPath("getPayrollRun", { path: { id } }),
    adaptPayrollRun,
    s,
  );
export const createPayrollRun = (l: ApiLocale, body: unknown) =>
  mutate(
    l,
    "runs.create",
    generatedOperationPath("createPayrollRun"),
    adaptPayrollRun,
    body,
  );
export const payrollAction = (
  l: ApiLocale,
  id: string,
  action: "calculate" | "submit" | "approve" | "post",
) =>
  mutate(
    l,
    `runs.${action}`,
    generatedOperationPath(
      action === "calculate"
        ? "calculatePayrollRun"
        : action === "submit"
          ? "submitPayrollRun"
          : action === "approve"
            ? "approvePayrollRun"
            : "postPayrollRun",
      { path: { id } },
    ),
    adaptPayrollRun,
  );
export const loadAdvances = (l: ApiLocale, s?: AbortSignal) =>
  request(
    l,
    "advances.list",
    generatedOperationPath("searchAdvancePaymentRequests"),
    adaptAdvances,
    s,
  );
export const createAdvance = (l: ApiLocale, body: unknown) =>
  mutate(
    l,
    "advances.create",
    generatedOperationPath("createAdvancePaymentRequest"),
    adaptAdvance,
    body,
  );
export const approveAdvance = (l: ApiLocale, id: string) =>
  mutate(
    l,
    "advances.approve",
    generatedOperationPath("approveAdvancePaymentRequest", { path: { id } }),
    adaptAdvance,
  );

function adaptAdvance(value: unknown) {
  const advance = adaptAdvances([value])[0];
  if (advance === undefined)
    throw new Error("Invalid payroll advance response");
  return advance;
}
export const loadEos = (l: ApiLocale, s?: AbortSignal) =>
  request(
    l,
    "eos.list",
    generatedOperationPath("searchEndOfServiceCalculations"),
    adaptEosList,
    s,
  );
export const previewEos = (
  l: ApiLocale,
  employeeId: string,
  end: string,
  s?: AbortSignal,
) =>
  request(
    l,
    "eos.preview",
    generatedOperationPath("previewEndOfService", {
      path: { employeeId },
      query: { serviceEnd: end },
    }),
    adaptEos,
    s,
  );
export const calculateEos = (l: ApiLocale, employeeId: string, end: string) =>
  mutate(
    l,
    "eos.calculate",
    generatedOperationPath("calculateEndOfService", { path: { employeeId } }),
    adaptEos,
    { serviceEnd: end },
  );
