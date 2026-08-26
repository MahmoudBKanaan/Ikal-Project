import {
  generatedOperationPath,
  type GeneratedOperationId,
} from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import {
  adaptAccount,
  adaptOutbox,
  integrationAdapters,
  type Account,
  type OutboxEvent,
} from "./model";
type Op = GeneratedOperationId;
const object = (v: unknown) => {
  if (typeof v !== "object" || v === null || Array.isArray(v))
    throw new TypeError("Expected object");
  return v as Record<string, unknown>;
};
async function read<T>(
  l: ApiLocale,
  op: Op,
  parse: (v: unknown) => T,
  signal?: AbortSignal,
  path?: Record<string, string>,
): Promise<T> {
  return (
    await apiRequest({
      operationKey: `integrations.${op}`,
      path: generatedOperationPath(op, path ? { path } : undefined),
      locale: l,
      parseData: parse,
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}
async function command<T>(
  l: ApiLocale,
  op: Op,
  method: "POST" | "PATCH" | "DELETE",
  parse: (v: unknown) => T,
  body?: unknown,
  path?: Record<string, string>,
  query?: Record<string, string>,
): Promise<T> {
  return (
    await apiRequest({
      operationKey: `integrations.${op}`,
      path: generatedOperationPath(op, {
        ...(path ? { path } : {}),
        ...(query ? { query } : {}),
      }),
      locale: l,
      method,
      headers: { "Content-Type": "application/json" },
      ...(body === undefined ? {} : { body: JSON.stringify(body) }),
      idempotencyKey: crypto.randomUUID(),
      parseData: parse,
      retryMode: "none",
    })
  ).data;
}
export interface AccountDraft {
  readonly providerId: string;
  readonly legalEntityId: string | null;
  readonly brandId: string | null;
  readonly externalAccountId?: string;
  readonly displayName: string;
  readonly credentialSecretRef: string | null;
  readonly status: "ACTIVE" | "INACTIVE" | "ERROR";
}
export interface FaultDraft {
  readonly provider: string;
  readonly operation?: string;
  readonly mode: "FAIL" | "TIMEOUT" | "DEAD_LETTER";
  readonly remainingCalls?: number;
  readonly reason: string;
}
export async function loadIntegrations(l: ApiLocale, signal?: AbortSignal) {
  const [providers, accounts, health, outbox, inbox] = await Promise.all([
    read(
      l,
      "searchIntegrationProviders",
      integrationAdapters.providers,
      signal,
    ),
    read(l, "searchIntegrationAccounts", integrationAdapters.accounts, signal),
    read(l, "getIntegrationProviderHealth", integrationAdapters.health, signal),
    read(l, "searchIntegrationOutbox", integrationAdapters.outbox, signal),
    read(l, "searchIntegrationInbox", integrationAdapters.inbox, signal),
  ]);
  return Object.freeze({ providers, accounts, health, outbox, inbox });
}
export const loadOutboxDetail = (
  l: ApiLocale,
  id: string,
  signal?: AbortSignal,
) =>
  read(
    l,
    "getIntegrationOutboxEvent",
    integrationAdapters.outboxDetail,
    signal,
    { id },
  );
export const loadInboxDetail = (
  l: ApiLocale,
  id: string,
  signal?: AbortSignal,
) =>
  read(l, "getIntegrationInboxEvent", integrationAdapters.inboxDetail, signal, {
    id,
  });
export const createAccount = (
  l: ApiLocale,
  v: AccountDraft,
): Promise<Account> =>
  command(l, "createIntegrationAccount", "POST", adaptAccount, v);
export const updateAccount = (
  l: ApiLocale,
  id: string,
  v: AccountDraft,
): Promise<Account> =>
  command(
    l,
    "updateIntegrationAccount",
    "PATCH",
    adaptAccount,
    {
      legalEntityId: v.legalEntityId,
      brandId: v.brandId,
      displayName: v.displayName,
      ...(v.credentialSecretRef
        ? { credentialSecretRef: v.credentialSecretRef }
        : {}),
      status: v.status,
    },
    { id },
  );
export const retryOutbox = (l: ApiLocale, id: string): Promise<OutboxEvent> =>
  command(l, "retryIntegrationOutboxEvent", "POST", adaptOutbox, undefined, {
    id,
  });
export const deadLetterOutbox = (
  l: ApiLocale,
  id: string,
  reason: string,
): Promise<OutboxEvent> =>
  command(
    l,
    "deadLetterIntegrationOutboxEvent",
    "POST",
    adaptOutbox,
    { reason },
    { id },
  );
export const configureProviderFault = (l: ApiLocale, v: FaultDraft) =>
  command(
    l,
    "configureDevProviderFault",
    "POST",
    (x) => Object.freeze(object(x)),
    v,
  );
export const clearProviderFaults = (l: ApiLocale, provider?: string) =>
  command(
    l,
    "clearDevProviderFaults",
    "DELETE",
    (x) => Object.freeze(object(x)),
    undefined,
    undefined,
    provider ? { provider } : undefined,
  );
export const runDevOutbox = (l: ApiLocale) =>
  command(l, "runDevOutbox", "POST", (x) => Object.freeze(object(x)));
