import type { CurrentScope } from "@shared/scope/current-scope";

type Json = Record<string, unknown>;
const object = (value: unknown): Json => {
  if (typeof value !== "object" || value === null || Array.isArray(value))
    throw new TypeError("Expected notification object");
  return value as Json;
};
const text = (value: unknown, field: string) => {
  if (typeof value !== "string" || value.length === 0)
    throw new TypeError(`${field} is invalid`);
  return value;
};
const optionalText = (value: unknown) =>
  value == null ? null : text(value, "text");
const number = (value: unknown, field: string) => {
  if (typeof value !== "number" || !Number.isFinite(value))
    throw new TypeError(`${field} is invalid`);
  return value;
};
const page = <T>(value: unknown, adapt: (item: unknown) => T) => {
  const source = object(value);
  if (!Array.isArray(source["content"]))
    throw new TypeError("content is invalid");
  return Object.freeze(source["content"].map(adapt));
};

export type NotificationChannel =
  "IN_APP" | "EMAIL" | "SMS" | "WHATSAPP" | "PUSH";
export type TemplateStatus = "ACTIVE" | "INACTIVE";

export interface NotificationTemplate {
  readonly id: string;
  readonly code: string;
  readonly titleEn: string;
  readonly titleAr: string;
  readonly bodyEn: string;
  readonly bodyAr: string;
  readonly channel: NotificationChannel;
  readonly status: TemplateStatus;
  readonly createdAt: string;
  readonly updatedAt: string;
}

export interface NotificationDispatch {
  readonly id: string;
  readonly templateId: string;
  readonly templateCode: string;
  readonly recipientUserId: string;
  readonly type: string;
  readonly channel: NotificationChannel;
  readonly locale: "ar" | "en";
  readonly title: string;
  readonly body: string;
  readonly status: "PENDING" | "SENT" | "FAILED";
  readonly attemptCount: number;
  readonly allowedActions: readonly string[];
  readonly lastError: string | null;
  readonly sentAt: string | null;
  readonly createdAt: string;
}

export interface DeliveryAttempt {
  readonly id: string;
  readonly attemptNumber: number;
  readonly channel: NotificationChannel;
  readonly provider: string;
  readonly destinationMasked: string | null;
  readonly status: "PENDING" | "SENT" | "FAILED";
  readonly externalId: string | null;
  readonly lastError: string | null;
  readonly attemptedAt: string;
}

export interface Preview {
  readonly locale: "ar" | "en";
  readonly title: string;
  readonly body: string;
}

export const adaptTemplate = (value: unknown): NotificationTemplate => {
  const x = object(value);
  return Object.freeze({
    id: text(x["id"], "id"),
    code: text(x["code"], "code"),
    titleEn: text(x["titleEn"], "titleEn"),
    titleAr: text(x["titleAr"], "titleAr"),
    bodyEn: text(x["bodyEn"], "bodyEn"),
    bodyAr: text(x["bodyAr"], "bodyAr"),
    channel: text(x["channel"], "channel") as NotificationChannel,
    status: text(x["status"], "status") as TemplateStatus,
    createdAt: text(x["createdAt"], "createdAt"),
    updatedAt: text(x["updatedAt"], "updatedAt"),
  });
};

export const adaptDispatch = (value: unknown): NotificationDispatch => {
  const x = object(value);
  return Object.freeze({
    id: text(x["id"], "id"),
    templateId: text(x["templateId"], "templateId"),
    templateCode: text(x["templateCode"], "templateCode"),
    recipientUserId: text(x["recipientUserId"], "recipientUserId"),
    type: text(x["type"], "type"),
    channel: text(x["channel"], "channel") as NotificationChannel,
    locale: text(x["locale"], "locale") as "ar" | "en",
    title: text(x["title"], "title"),
    body: text(x["body"], "body"),
    status: text(x["status"], "status") as NotificationDispatch["status"],
    attemptCount: number(x["attemptCount"], "attemptCount"),
    allowedActions: Object.freeze(
      Array.isArray(x["allowedActions"])
        ? x["allowedActions"].map((v) => text(v, "allowedAction"))
        : [],
    ),
    lastError: optionalText(x["lastError"]),
    sentAt: optionalText(x["sentAt"]),
    createdAt: text(x["createdAt"], "createdAt"),
  });
};

export const adaptAttempt = (value: unknown): DeliveryAttempt => {
  const x = object(value);
  return Object.freeze({
    id: text(x["id"], "id"),
    attemptNumber: number(x["attemptNumber"], "attemptNumber"),
    channel: text(x["channel"], "channel") as NotificationChannel,
    provider: text(x["provider"], "provider"),
    destinationMasked: optionalText(x["destinationMasked"]),
    status: text(x["status"], "status") as DeliveryAttempt["status"],
    externalId: optionalText(x["externalId"]),
    lastError: optionalText(x["lastError"]),
    attemptedAt: text(x["attemptedAt"], "attemptedAt"),
  });
};

export const notificationAdapters = {
  templates: (value: unknown) => page(value, adaptTemplate),
  dispatches: (value: unknown) => page(value, adaptDispatch),
  attempts: (value: unknown) => page(value, adaptAttempt),
  preview: (value: unknown): Preview => {
    const x = object(value);
    return Object.freeze({
      locale: text(x["locale"], "locale") as "ar" | "en",
      title: text(x["title"], "title"),
      body: text(x["body"], "body"),
    });
  },
};

export const notificationQueryKey = (
  scope: CurrentScope,
  locale: string,
  id: string | null,
) => Object.freeze(["notifications", scope.company?.id ?? null, locale, id]);
