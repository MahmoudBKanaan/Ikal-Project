import {
  parseDecimalString,
  type DecimalString,
} from "@shared/api/adapters/money";
import type { CurrentScope } from "@shared/scope/current-scope";
type Json = Record<string, unknown>;
const obj = (v: unknown, label: string): Json => {
  if (typeof v !== "object" || v === null || Array.isArray(v))
    throw new TypeError(`${label} must be an object`);
  return v as Json;
};
const text = (x: Json, k: string) => {
  const v = x[k];
  if (typeof v !== "string" || !v) throw new TypeError(`${k} is invalid`);
  return v;
};
const nullable = (v: unknown) =>
  v == null
    ? null
    : typeof v === "string"
      ? v
      : (() => {
          throw new TypeError("text is invalid");
        })();
const list = <T>(v: unknown, a: (x: unknown) => T): readonly T[] => {
  if (!Array.isArray(v)) throw new TypeError("list is invalid");
  return Object.freeze(v.map(a));
};
export interface TaxInvoice {
  readonly id: string;
  readonly orderId: string;
  readonly invoiceNumber: string;
  readonly issuedAt: string;
  readonly taxExclusiveTotal: DecimalString;
  readonly taxTotal: DecimalString;
  readonly taxInclusiveTotal: DecimalString;
  readonly currency: string;
  readonly simulation: boolean;
  readonly status: string;
}
export interface TaxCode {
  readonly id: string;
  readonly legalEntityId: string;
  readonly code: string;
  readonly rate: DecimalString;
  readonly taxType: string;
  readonly category: string;
  readonly validFrom: string;
  readonly validTo: string | null;
  readonly status: string;
}
export interface ZatcaProfile {
  readonly id: string;
  readonly legalEntityId: string;
  readonly environment: string;
  readonly credentialReference: string;
  readonly simulation: boolean;
  readonly productionApproved: boolean;
  readonly clearanceEnabled: boolean;
  readonly reportingEnabled: boolean;
  readonly status: string;
  readonly disclaimer: string;
}
export interface VatReport {
  readonly id: string;
  readonly legalEntityId: string;
  readonly periodStart: string;
  readonly periodEnd: string;
  readonly status: string;
  readonly outputVat: DecimalString;
  readonly inputVat: DecimalString;
  readonly netVat: DecimalString;
  readonly generatedAt: string | null;
  readonly finalizedAt: string | null;
}
export interface ZatcaSubmission {
  readonly id: string | null;
  readonly invoiceId: string;
  readonly status: string;
  readonly outcome: string | null;
  readonly externalReference: string | null;
  readonly payloadSha256: string | null;
  readonly attemptCount: number;
  readonly nextRetryAt: string | null;
  readonly validationViolations: readonly string[];
}
export interface TaxWorkspace {
  readonly invoices: readonly TaxInvoice[];
  readonly taxCodes: readonly TaxCode[];
  readonly profiles: readonly ZatcaProfile[];
  readonly reports: readonly VatReport[];
  readonly selectedSubmission: ZatcaSubmission | null;
}
export const adaptInvoice = (v: unknown): TaxInvoice => {
  const x = obj(v, "invoice");
  return Object.freeze({
    id: text(x, "id"),
    orderId: text(x, "orderId"),
    invoiceNumber: text(x, "invoiceNumber"),
    issuedAt: text(x, "issuedAt"),
    taxExclusiveTotal: parseDecimalString(x["taxExclusiveTotal"]),
    taxTotal: parseDecimalString(x["taxTotal"]),
    taxInclusiveTotal: parseDecimalString(x["taxInclusiveTotal"]),
    currency: text(x, "currency"),
    simulation: x["simulation"] !== false,
    status: text(x, "status"),
  });
};
export const adaptTaxCode = (v: unknown): TaxCode => {
  const x = obj(v, "tax code");
  return Object.freeze({
    id: text(x, "id"),
    legalEntityId: text(x, "legalEntityId"),
    code: text(x, "code"),
    rate: parseDecimalString(x["rate"]),
    taxType: text(x, "taxType"),
    category: text(x, "category"),
    validFrom: text(x, "validFrom"),
    validTo: nullable(x["validTo"]),
    status: text(x, "status"),
  });
};
export const adaptProfile = (v: unknown): ZatcaProfile => {
  const x = obj(v, "profile");
  return Object.freeze({
    id: text(x, "id"),
    legalEntityId: text(x, "legalEntityId"),
    environment: text(x, "environment"),
    credentialReference: text(x, "credentialReference"),
    simulation: x["simulation"] === true,
    productionApproved: x["productionApproved"] === true,
    clearanceEnabled: x["clearanceEnabled"] === true,
    reportingEnabled: x["reportingEnabled"] === true,
    status: text(x, "status"),
    disclaimer: text(x, "disclaimer"),
  });
};
export const adaptReport = (v: unknown): VatReport => {
  const x = obj(v, "report");
  return Object.freeze({
    id: text(x, "id"),
    legalEntityId: text(x, "legalEntityId"),
    periodStart: text(x, "periodStart"),
    periodEnd: text(x, "periodEnd"),
    status: text(x, "status"),
    outputVat: parseDecimalString(x["outputVat"]),
    inputVat: parseDecimalString(x["inputVat"]),
    netVat: parseDecimalString(x["netVat"]),
    generatedAt: nullable(x["generatedAt"]),
    finalizedAt: nullable(x["finalizedAt"]),
  });
};
export const adaptSubmission = (v: unknown): ZatcaSubmission => {
  const x = obj(v, "submission");
  return Object.freeze({
    id: nullable(x["id"]),
    invoiceId: text(x, "invoiceId"),
    status: text(x, "status"),
    outcome: nullable(x["outcome"]),
    externalReference: nullable(x["externalReference"]),
    payloadSha256: nullable(x["payloadSha256"]),
    attemptCount: Number(x["attemptCount"]),
    nextRetryAt: nullable(x["nextRetryAt"]),
    validationViolations: list(x["validationViolations"], (y) => String(y)),
  });
};
export const taxAdapters = {
  invoices: (v: unknown) => list(v, adaptInvoice),
  codes: (v: unknown) => list(v, adaptTaxCode),
  profiles: (v: unknown) => list(v, adaptProfile),
  reports: (v: unknown) => list(v, adaptReport),
};
export const taxQueryKey = (
  scope: CurrentScope,
  locale: string,
  id: string | null,
) =>
  Object.freeze([
    "tax-zatca",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    locale,
    id,
  ] as const);
