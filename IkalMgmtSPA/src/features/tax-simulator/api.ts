import {
  generatedOperationPath,
  type GeneratedOperationId,
} from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import {
  adaptProfile,
  adaptReport,
  adaptSubmission,
  adaptTaxCode,
  taxAdapters,
  type TaxWorkspace,
} from "./model";
type Op = GeneratedOperationId;
async function read<T>(
  locale: ApiLocale,
  op: Op,
  parseData: (v: unknown) => T,
  query?: Record<string, string>,
  path?: Record<string, string>,
  signal?: AbortSignal,
): Promise<T> {
  return (
    await apiRequest({
      operationKey: `tax.${op}`,
      path: generatedOperationPath(op, {
        ...(query ? { query } : {}),
        ...(path ? { path } : {}),
      }),
      locale,
      parseData,
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}
async function write<T>(
  locale: ApiLocale,
  op: Op,
  parseData: (v: unknown) => T,
  body?: unknown,
  path?: Record<string, string>,
): Promise<T> {
  return (
    await apiRequest({
      operationKey: `tax.${op}`,
      path: generatedOperationPath(op, path ? { path } : undefined),
      locale,
      method:
        op === "updateTaxCode" || op === "updateZatcaProfile"
          ? "PATCH"
          : "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body ?? {}),
      idempotencyKey: crypto.randomUUID(),
      parseData,
      retryMode: "none",
    })
  ).data;
}
export async function loadTaxWorkspace(
  locale: ApiLocale,
  legalEntityId: string,
  submissionId: string | null,
  view: "codes" | "profiles" | "reports" | "invoices" | "submission",
  signal?: AbortSignal,
): Promise<TaxWorkspace> {
  const [invoices, taxCodes, profiles, reports, selectedSubmission] =
    await Promise.all([
      view === "invoices"
        ? read(
            locale,
            "searchTaxInvoices",
            taxAdapters.invoices,
            { legalEntityId },
            undefined,
            signal,
          )
        : [],
      view === "codes"
        ? read(
            locale,
            "searchTaxCodes",
            taxAdapters.codes,
            { legalEntityId },
            undefined,
            signal,
          )
        : [],
      view === "profiles"
        ? read(
            locale,
            "searchZatcaProfiles",
            taxAdapters.profiles,
            { legalEntityId },
            undefined,
            signal,
          )
        : [],
      view === "reports"
        ? read(
            locale,
            "searchVatReports",
            taxAdapters.reports,
            { legalEntityId },
            undefined,
            signal,
          )
        : [],
      submissionId
        ? read(
            locale,
            "getZatcaSubmission",
            adaptSubmission,
            undefined,
            { id: submissionId },
            signal,
          )
        : null,
    ]);
  return Object.freeze({
    invoices,
    taxCodes,
    profiles,
    reports,
    selectedSubmission,
  });
}
export interface TaxCodeDraft {
  readonly legalEntityId: string;
  readonly code: string;
  readonly rate: string;
  readonly taxType: string;
  readonly category: string;
  readonly validFrom: string;
  readonly validTo: string | null;
  readonly status: string;
}
export interface ProfileDraft {
  readonly environment: string;
  readonly status: string;
  readonly simulation: boolean;
  readonly clearanceEnabled: boolean;
  readonly reportingEnabled: boolean;
}
export interface ReportDraft {
  readonly legalEntityId: string;
  readonly periodStart: string;
  readonly periodEnd: string;
}
export const createTaxCode = (l: ApiLocale, v: TaxCodeDraft) =>
  write(l, "createTaxCode", adaptTaxCode, v);
export const updateTaxCode = (l: ApiLocale, id: string, v: TaxCodeDraft) =>
  write(l, "updateTaxCode", adaptTaxCode, v, { id });
export const updateProfile = (l: ApiLocale, id: string, v: ProfileDraft) =>
  write(l, "updateZatcaProfile", adaptProfile, v, { id });
export const generateReport = (l: ApiLocale, v: ReportDraft) =>
  write(l, "generateVatReport", adaptReport, v);
export const finalizeReport = (l: ApiLocale, id: string) =>
  write(l, "finalizeVatReport", adaptReport, undefined, { id });
export const validateInvoice = (l: ApiLocale, id: string) =>
  write(l, "validateZatcaInvoice", adaptSubmission, undefined, {
    invoiceId: id,
  });
export const submitInvoice = (l: ApiLocale, id: string) =>
  write(l, "submitZatcaInvoice", adaptSubmission, undefined, { invoiceId: id });
export const injectResult = (
  l: ApiLocale,
  submissionId: string,
  outcome: string,
) =>
  write(l, "injectZatcaSimulatorResult", adaptSubmission, {
    submissionId,
    outcome,
  });
export const retrySubmission = (l: ApiLocale, id: string) =>
  write(l, "retryZatcaSubmission", adaptSubmission, undefined, { id });
