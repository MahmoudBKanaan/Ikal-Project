import type { CurrentScope } from "@shared/scope/current-scope";
type Json = Record<string, unknown>;
const object = (v: unknown): Json => {
  if (typeof v !== "object" || v === null || Array.isArray(v))
    throw new TypeError("Expected integration object");
  return v as Json;
};
const text = (v: unknown, field: string) => {
  if (typeof v !== "string" || v.length === 0)
    throw new TypeError(`${field} is invalid`);
  return v;
};
const optionalText = (v: unknown) => (v == null ? null : text(v, "text"));
const count = (v: unknown, field: string) => {
  if (typeof v !== "number" || !Number.isFinite(v))
    throw new TypeError(`${field} is invalid`);
  return v;
};
const boolean = (v: unknown, field: string) => {
  if (typeof v !== "boolean") throw new TypeError(`${field} is invalid`);
  return v;
};
const page = <T>(v: unknown, adapt: (x: unknown) => T) => {
  const x = object(v);
  if (!Array.isArray(x["content"])) throw new TypeError("content is invalid");
  return Object.freeze(x["content"].map(adapt));
};

export interface Provider {
  readonly id: string;
  readonly code: string;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly type: string;
  readonly status: string;
}
export interface Account {
  readonly id: string;
  readonly providerId: string;
  readonly legalEntityId: string | null;
  readonly brandId: string | null;
  readonly externalAccountId: string;
  readonly displayName: string;
  readonly credentialConfigured: boolean;
  readonly status: "ACTIVE" | "INACTIVE" | "ERROR";
  readonly createdAt: string;
  readonly updatedAt: string;
}
export interface OutboxEvent {
  readonly id: string;
  readonly aggregateType: string;
  readonly aggregateId: string;
  readonly eventType: string;
  readonly status:
    "PENDING" | "PROCESSING" | "PUBLISHED" | "FAILED" | "DEAD_LETTER";
  readonly attemptCount: number;
  readonly allowedActions: readonly string[];
  readonly nextAttemptAt: string | null;
  readonly lastError: string | null;
  readonly createdAt: string;
}
export interface OutboxDetail {
  readonly event: OutboxEvent;
  readonly rawPayloadAvailable: boolean;
  readonly rawPayloadAuthorized: boolean;
  readonly payloadJson: string | null;
  readonly deadLetteredAt: string | null;
  readonly deadLetterReason: string | null;
}
export interface InboxEvent {
  readonly id: string;
  readonly provider: string;
  readonly externalEventId: string;
  readonly status: "RECEIVED" | "PROCESSING" | "PROCESSED" | "FAILED";
  readonly receivedAt: string;
  readonly createdAt: string;
}
export interface InboxDetail {
  readonly event: InboxEvent;
  readonly payloadHash: string;
  readonly rawPayloadRetained: boolean;
}
export interface ProviderHealth {
  readonly providerId: string;
  readonly code: string;
  readonly status: string;
  readonly activeAccounts: number;
  readonly errorAccounts: number;
}
export interface Health {
  readonly status: string;
  readonly environment: string;
  readonly checkedAt: string;
  readonly failedOutboxEvents: number;
  readonly deadLetterEvents: number;
  readonly failedInboxEvents: number;
  readonly providers: readonly ProviderHealth[];
}

export const adaptProvider = (v: unknown): Provider => {
  const x = object(v);
  return Object.freeze({
    id: text(x["id"], "id"),
    code: text(x["code"], "code"),
    nameEn: text(x["nameEn"], "nameEn"),
    nameAr: text(x["nameAr"], "nameAr"),
    type: text(x["type"], "type"),
    status: text(x["status"], "status"),
  });
};
export const adaptAccount = (v: unknown): Account => {
  const x = object(v);
  return Object.freeze({
    id: text(x["id"], "id"),
    providerId: text(x["providerId"], "providerId"),
    legalEntityId: optionalText(x["legalEntityId"]),
    brandId: optionalText(x["brandId"]),
    externalAccountId: text(x["externalAccountId"], "externalAccountId"),
    displayName: text(x["displayName"], "displayName"),
    credentialConfigured: boolean(
      x["credentialConfigured"],
      "credentialConfigured",
    ),
    status: text(x["status"], "status") as Account["status"],
    createdAt: text(x["createdAt"], "createdAt"),
    updatedAt: text(x["updatedAt"], "updatedAt"),
  });
};
export const adaptOutbox = (v: unknown): OutboxEvent => {
  const x = object(v);
  return Object.freeze({
    id: text(x["id"], "id"),
    aggregateType: text(x["aggregateType"], "aggregateType"),
    aggregateId: text(x["aggregateId"], "aggregateId"),
    eventType: text(x["eventType"], "eventType"),
    status: text(x["status"], "status") as OutboxEvent["status"],
    attemptCount: count(x["attemptCount"], "attemptCount"),
    allowedActions: Object.freeze(
      Array.isArray(x["allowedActions"])
        ? x["allowedActions"].map((v) => text(v, "allowedAction"))
        : [],
    ),
    nextAttemptAt: optionalText(x["nextAttemptAt"]),
    lastError: optionalText(x["lastError"]),
    createdAt: text(x["createdAt"], "createdAt"),
  });
};
export const adaptInbox = (v: unknown): InboxEvent => {
  const x = object(v);
  return Object.freeze({
    id: text(x["id"], "id"),
    provider: text(x["provider"], "provider"),
    externalEventId: text(x["externalEventId"], "externalEventId"),
    status: text(x["status"], "status") as InboxEvent["status"],
    receivedAt: text(x["receivedAt"], "receivedAt"),
    createdAt: text(x["createdAt"], "createdAt"),
  });
};
const adaptProviderHealth = (v: unknown): ProviderHealth => {
  const x = object(v);
  return Object.freeze({
    providerId: text(x["providerId"], "providerId"),
    code: text(x["code"], "code"),
    status: text(x["status"], "status"),
    activeAccounts: count(x["activeAccounts"], "activeAccounts"),
    errorAccounts: count(x["errorAccounts"], "errorAccounts"),
  });
};
export const integrationAdapters = {
  providers: (v: unknown) => page(v, adaptProvider),
  accounts: (v: unknown) => page(v, adaptAccount),
  outbox: (v: unknown) => page(v, adaptOutbox),
  inbox: (v: unknown) => page(v, adaptInbox),
  account: adaptAccount,
  outboxEvent: adaptOutbox,
  outboxDetail: (v: unknown): OutboxDetail => {
    const x = object(v);
    return Object.freeze({
      event: adaptOutbox(x["event"]),
      rawPayloadAvailable: boolean(
        x["rawPayloadAvailable"],
        "rawPayloadAvailable",
      ),
      rawPayloadAuthorized: boolean(
        x["rawPayloadAuthorized"],
        "rawPayloadAuthorized",
      ),
      payloadJson: optionalText(x["payloadJson"]),
      deadLetteredAt: optionalText(x["deadLetteredAt"]),
      deadLetterReason: optionalText(x["deadLetterReason"]),
    });
  },
  inboxDetail: (v: unknown): InboxDetail => {
    const x = object(v);
    return Object.freeze({
      event: adaptInbox(x["event"]),
      payloadHash: text(x["payloadHash"], "payloadHash"),
      rawPayloadRetained: boolean(
        x["rawPayloadRetained"],
        "rawPayloadRetained",
      ),
    });
  },
  health: (v: unknown): Health => {
    const x = object(v);
    if (!Array.isArray(x["providers"]))
      throw new TypeError("providers is invalid");
    return Object.freeze({
      status: text(x["status"], "status"),
      environment: text(x["environment"], "environment"),
      checkedAt: text(x["checkedAt"], "checkedAt"),
      failedOutboxEvents: count(x["failedOutboxEvents"], "failedOutboxEvents"),
      deadLetterEvents: count(x["deadLetterEvents"], "deadLetterEvents"),
      failedInboxEvents: count(x["failedInboxEvents"], "failedInboxEvents"),
      providers: Object.freeze(x["providers"].map(adaptProviderHealth)),
    });
  },
};
export const integrationQueryKey = (
  scope: CurrentScope,
  locale: string,
  resource: string | null,
) =>
  Object.freeze([
    "integrations",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    locale,
    resource,
  ]);
