import {
  parseDecimalString,
  type DecimalString,
} from "@shared/api/adapters/money";

export interface OpsRecord {
  readonly id: string;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly code: string | null;
  readonly status: string;
  readonly amount: DecimalString | null;
  readonly currency: string | null;
  readonly notes: string | null;
}

export type OpsModuleState =
  | { readonly kind: "loading" }
  | { readonly kind: "empty" }
  | { readonly kind: "error" }
  | { readonly kind: "submitting" }
  | {
      readonly kind: "success";
      readonly records: readonly OpsRecord[];
      readonly extras?: readonly {
        readonly titleEn: string;
        readonly titleAr: string;
        readonly records: readonly OpsRecord[];
      }[];
    };

export function adaptOpsRecord(value: unknown): OpsRecord {
  if (typeof value !== "object" || value === null) {
    throw new TypeError("Invalid operational record");
  }
  const record = value as Record<string, unknown>;
  const id = firstText(record, ["id", "code"], "unknown");
  return Object.freeze({
    id,
    nameEn: firstText(record, ["nameEn", "titleEn", "displayName", "code"], id),
    nameAr: firstText(record, ["nameAr", "titleAr", "displayName", "code"], id),
    code: typeof record["code"] === "string" ? record["code"] : null,
    status: firstText(record, ["status"], "READY"),
    amount: monetaryAmount(record),
    currency:
      typeof record["currency"] === "string" ? record["currency"] : null,
    notes: typeof record["notes"] === "string" ? record["notes"] : null,
  });
}

function firstText(
  record: Record<string, unknown>,
  keys: readonly string[],
  fallback: string,
): string {
  for (const key of keys) {
    const value = record[key];
    if (typeof value === "string" && value.length > 0) return value;
  }
  return fallback;
}

function monetaryAmount(record: Record<string, unknown>): DecimalString | null {
  const value = record["netTotal"] ?? record["amount"] ?? record["total"];
  return value === null || value === undefined
    ? null
    : parseDecimalString(value);
}
