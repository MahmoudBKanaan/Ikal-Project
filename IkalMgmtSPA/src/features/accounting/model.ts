import type { CurrentScope } from "@shared/scope/current-scope";

import { collectionContent } from "@shared/api/adapters/collection";

type Json = Record<string, unknown>;
const object = (value: unknown): Json => {
  if (typeof value !== "object" || value === null || Array.isArray(value))
    throw new TypeError("Expected object");
  return value as Json;
};
const text = (v: unknown, name: string) => {
  if (typeof v !== "string" || v.length === 0)
    throw new TypeError(`${name} is invalid`);
  return v;
};
const nullableText = (v: unknown) => (v == null ? null : text(v, "text"));
const list = <T>(v: unknown, adapt: (item: unknown) => T): readonly T[] => {
  const content = collectionContent(v);
  if (!Array.isArray(content)) throw new TypeError("Expected list");
  return Object.freeze(content.map(adapt));
};

export interface Account {
  readonly id: string;
  readonly legalEntityId: string;
  readonly parentAccountId: string | null;
  readonly code: string;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly accountType:
    "ASSET" | "LIABILITY" | "EQUITY" | "REVENUE" | "EXPENSE";
  readonly status: "ACTIVE" | "INACTIVE";
}
export interface Period {
  readonly id: string;
  readonly legalEntityId: string;
  readonly code: string;
  readonly startDate: string;
  readonly endDate: string;
  readonly status: "OPEN" | "CLOSED";
  readonly closedAt: string | null;
  readonly reopenReason: string | null;
}
export interface JournalLine {
  readonly id: string;
  readonly lineNumber: number;
  readonly accountId: string;
  readonly description: string | null;
  readonly debit: string;
  readonly credit: string;
  readonly currency: string;
}
export interface Journal {
  readonly id: string;
  readonly legalEntityId: string;
  readonly periodId: string;
  readonly entryNumber: string;
  readonly entryDate: string;
  readonly currency: string;
  readonly sourceType: string;
  readonly sourceId: string | null;
  readonly reference: string | null;
  readonly description: string;
  readonly status: "DRAFT" | "POSTED" | "REVERSED";
  readonly totalDebit: string;
  readonly totalCredit: string;
  readonly reversalOfJournalId: string | null;
  readonly reversedByJournalId: string | null;
  readonly reversalReason: string | null;
  readonly lines: readonly JournalLine[];
}
export interface LedgerEntry {
  readonly journalEntryId: string;
  readonly entryNumber: string;
  readonly entryDate: string;
  readonly accountId: string;
  readonly accountCode: string;
  readonly accountNameEn: string;
  readonly accountNameAr: string;
  readonly debit: string;
  readonly credit: string;
  readonly currency: string;
  readonly runningBalance: string;
}
export interface SourcePosting {
  readonly sourceType: string;
  readonly sourceId: string;
  readonly legalEntityId: string;
  readonly sourceStatus: string;
  readonly sourceReference: string;
  readonly sourceAmount: string;
  readonly currency: string;
  readonly sourceDate: string;
  readonly journalId: string | null;
  readonly journalStatus: string | null;
  readonly totalDebit: string | null;
  readonly totalCredit: string | null;
  readonly reversedByJournalId: string | null;
  readonly reconciliationStatus:
    "MISSING" | "AMOUNT_MISMATCH" | "REVERSED" | "RECONCILED" | "UNPOSTED";
}

const account = (v: unknown): Account => {
  const x = object(v);
  return Object.freeze({
    id: text(x["id"], "id"),
    legalEntityId: text(x["legalEntityId"], "legalEntityId"),
    parentAccountId: nullableText(x["parentAccountId"]),
    code: text(x["code"], "code"),
    nameEn: text(x["nameEn"], "nameEn"),
    nameAr: text(x["nameAr"], "nameAr"),
    accountType: text(
      x["accountType"],
      "accountType",
    ) as Account["accountType"],
    status: text(x["status"], "status") as Account["status"],
  });
};
const period = (v: unknown): Period => {
  const x = object(v);
  return Object.freeze({
    id: text(x["id"], "id"),
    legalEntityId: text(x["legalEntityId"], "legalEntityId"),
    code: text(x["code"], "code"),
    startDate: text(x["startDate"], "startDate"),
    endDate: text(x["endDate"], "endDate"),
    status: text(x["status"], "status") as Period["status"],
    closedAt: nullableText(x["closedAt"]),
    reopenReason: nullableText(x["reopenReason"]),
  });
};
const line = (v: unknown): JournalLine => {
  const x = object(v);
  return Object.freeze({
    id: text(x["id"], "id"),
    lineNumber: Number(x["lineNumber"]),
    accountId: text(x["accountId"], "accountId"),
    description: nullableText(x["description"]),
    debit: String(x["debit"]),
    credit: String(x["credit"]),
    currency: text(x["currency"], "currency"),
  });
};
export const adaptJournal = (v: unknown): Journal => {
  const x = object(v);
  return Object.freeze({
    id: text(x["id"], "id"),
    legalEntityId: text(x["legalEntityId"], "legalEntityId"),
    periodId: text(x["periodId"], "periodId"),
    entryNumber: text(x["entryNumber"], "entryNumber"),
    entryDate: text(x["entryDate"], "entryDate"),
    currency: text(x["currency"], "currency"),
    sourceType: text(x["sourceType"], "sourceType"),
    sourceId: nullableText(x["sourceId"]),
    reference: nullableText(x["reference"]),
    description: text(x["description"], "description"),
    status: text(x["status"], "status") as Journal["status"],
    totalDebit: String(x["totalDebit"]),
    totalCredit: String(x["totalCredit"]),
    reversalOfJournalId: nullableText(x["reversalOfJournalId"]),
    reversedByJournalId: nullableText(x["reversedByJournalId"]),
    reversalReason: nullableText(x["reversalReason"]),
    lines: list(x["lines"], line),
  });
};
const ledger = (v: unknown): LedgerEntry => {
  const x = object(v);
  return Object.freeze({
    journalEntryId: text(x["journalEntryId"], "journalEntryId"),
    entryNumber: text(x["entryNumber"], "entryNumber"),
    entryDate: text(x["entryDate"], "entryDate"),
    accountId: text(x["accountId"], "accountId"),
    accountCode: text(x["accountCode"], "accountCode"),
    accountNameEn: text(x["accountNameEn"], "accountNameEn"),
    accountNameAr: text(x["accountNameAr"], "accountNameAr"),
    debit: String(x["debit"]),
    credit: String(x["credit"]),
    currency: text(x["currency"], "currency"),
    runningBalance: String(x["runningBalance"]),
  });
};
const source = (v: unknown): SourcePosting => {
  const x = object(v);
  return Object.freeze({
    sourceType: text(x["sourceType"], "sourceType"),
    sourceId: text(x["sourceId"], "sourceId"),
    legalEntityId: text(x["legalEntityId"], "legalEntityId"),
    sourceStatus: text(x["sourceStatus"], "sourceStatus"),
    sourceReference: text(x["sourceReference"], "sourceReference"),
    sourceAmount: String(x["sourceAmount"]),
    currency: text(x["currency"], "currency"),
    sourceDate: text(x["sourceDate"], "sourceDate"),
    journalId: nullableText(x["journalId"]),
    journalStatus: nullableText(x["journalStatus"]),
    totalDebit: toNullableText(x["totalDebit"]),
    totalCredit: toNullableText(x["totalCredit"]),
    reversedByJournalId: nullableText(x["reversedByJournalId"]),
    reconciliationStatus: text(
      x["reconciliationStatus"],
      "reconciliationStatus",
    ) as SourcePosting["reconciliationStatus"],
  });
};
export const accountingAdapters = {
  accounts: (v: unknown) => list(v, account),
  periods: (v: unknown) => list(v, period),
  journals: (v: unknown) => list(v, adaptJournal),
  ledger: (v: unknown) => list(v, ledger),
  sourcePostings: (v: unknown) => list(v, source),
  account,
  period,
};
export interface AccountingWorkspace {
  readonly accounts: readonly Account[];
  readonly periods: readonly Period[];
  readonly journals: readonly Journal[];
  readonly ledger: readonly LedgerEntry[];
  readonly sourcePostings: readonly SourcePosting[];
  readonly selectedJournal: Journal | null;
}
export const accountingQueryKey = (
  scope: CurrentScope,
  locale: string,
  id: string | null,
) =>
  Object.freeze([
    "accounting",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    locale,
    id,
  ] as const);
import { toNullableText } from "@shared/api/adapters/value-coercion";
