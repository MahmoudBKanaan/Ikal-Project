import {
  generatedOperationPath,
  type GeneratedOperationId,
} from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import {
  accountingAdapters,
  adaptJournal,
  type AccountingWorkspace,
  type Journal,
} from "./model";
type Op = GeneratedOperationId;
async function read<T>(
  locale: ApiLocale,
  operationId: Op,
  parseData: (v: unknown) => T,
  signal?: AbortSignal,
  path?: Record<string, string>,
): Promise<T> {
  return (
    await apiRequest({
      operationKey: `accounting.${operationId}`,
      path: generatedOperationPath(operationId, path ? { path } : undefined),
      locale,
      parseData,
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}
async function write<T>(
  locale: ApiLocale,
  operationId: Op,
  method: "POST" | "PATCH",
  parseData: (v: unknown) => T,
  body?: unknown,
  path?: Record<string, string>,
): Promise<T> {
  return (
    await apiRequest({
      operationKey: `accounting.${operationId}`,
      path: generatedOperationPath(operationId, path ? { path } : undefined),
      locale,
      method,
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body ?? {}),
      idempotencyKey: crypto.randomUUID(),
      parseData,
      retryMode: "none",
    })
  ).data;
}
export async function loadAccounting(
  locale: ApiLocale,
  journalId: string | null,
  signal?: AbortSignal,
): Promise<AccountingWorkspace> {
  const [accounts, periods, journals, ledger, sourcePostings, selectedJournal] =
    await Promise.all([
      read(
        locale,
        "searchChartOfAccounts",
        accountingAdapters.accounts,
        signal,
      ),
      read(
        locale,
        "searchAccountingPeriods",
        accountingAdapters.periods,
        signal,
      ),
      read(locale, "searchJournalEntries", accountingAdapters.journals, signal),
      read(locale, "getGeneralLedger", accountingAdapters.ledger, signal),
      read(
        locale,
        "reconcileAccountingSourcePostings",
        accountingAdapters.sourcePostings,
        signal,
      ),
      journalId
        ? read(locale, "getJournalEntry", adaptJournal, signal, {
            id: journalId,
          })
        : null,
    ]);
  return Object.freeze({
    accounts,
    periods,
    journals,
    ledger,
    sourcePostings,
    selectedJournal,
  });
}
export interface AccountDraft {
  readonly legalEntityId: string;
  readonly parentAccountId: string | null;
  readonly code: string;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly accountType: string;
  readonly status: string;
}
export interface PeriodDraft {
  readonly legalEntityId: string;
  readonly code: string;
  readonly startDate: string;
  readonly endDate: string;
}
export interface JournalDraft {
  readonly legalEntityId: string;
  readonly periodId: string;
  readonly entryNumber: string;
  readonly entryDate: string;
  readonly currency: string;
  readonly sourceType: string;
  readonly sourceId: string | null;
  readonly reference: string | null;
  readonly description: string;
  readonly lines: readonly {
    accountId: string;
    description: string;
    debit: string;
    credit: string;
    dimensions: Record<string, never>;
  }[];
}
export const createAccount = (l: ApiLocale, v: AccountDraft) =>
  write(l, "createChartOfAccount", "POST", accountingAdapters.account, v);
export const createPeriod = (l: ApiLocale, v: PeriodDraft) =>
  write(l, "createAccountingPeriod", "POST", accountingAdapters.period, v);
export const createJournal = (l: ApiLocale, v: JournalDraft) =>
  write(l, "createJournalEntry", "POST", adaptJournal, v);
export const closePeriod = (l: ApiLocale, id: string) =>
  write(
    l,
    "closeAccountingPeriod",
    "POST",
    accountingAdapters.period,
    undefined,
    { id },
  );
export const reopenPeriod = (l: ApiLocale, id: string, reason: string) =>
  write(
    l,
    "reopenAccountingPeriod",
    "POST",
    accountingAdapters.period,
    { reason },
    { id },
  );
export const postJournal = (l: ApiLocale, id: string): Promise<Journal> =>
  write(l, "postJournalEntry", "POST", adaptJournal, undefined, { id });
export const reverseJournal = (
  l: ApiLocale,
  id: string,
  reason: string,
): Promise<Journal> =>
  write(l, "reverseJournalEntry", "POST", adaptJournal, { reason }, { id });
