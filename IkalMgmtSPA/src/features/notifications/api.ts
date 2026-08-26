import {
  generatedOperationPath,
  type GeneratedOperationId,
} from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import {
  adaptDispatch,
  adaptTemplate,
  notificationAdapters,
  type NotificationChannel,
  type NotificationDispatch,
  type NotificationTemplate,
  type Preview,
  type TemplateStatus,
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
      operationKey: `notifications.${operationId}`,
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
  parseData: (v: unknown) => T,
  body?: unknown,
  path?: Record<string, string>,
): Promise<T> {
  return (
    await apiRequest({
      operationKey: `notifications.${operationId}`,
      path: generatedOperationPath(operationId, path ? { path } : undefined),
      locale,
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body ?? {}),
      idempotencyKey: crypto.randomUUID(),
      parseData,
      retryMode: "none",
    })
  ).data;
}

export interface TemplateDraft {
  readonly code?: string;
  readonly titleEn: string;
  readonly titleAr: string;
  readonly bodyEn: string;
  readonly bodyAr: string;
  readonly channel: NotificationChannel;
  readonly status?: TemplateStatus;
}
export interface SendDraft {
  readonly templateId: string;
  readonly recipientUserId: string;
  readonly type: string;
  readonly locale: "ar" | "en";
  readonly variables: Readonly<Record<string, string>>;
}

export const loadTemplates = (l: ApiLocale, signal?: AbortSignal) =>
  read(
    l,
    "searchNotificationTemplates",
    notificationAdapters.templates,
    signal,
  );
export const loadTemplate = (l: ApiLocale, id: string, signal?: AbortSignal) =>
  read(l, "getNotificationTemplate", adaptTemplate, signal, { id });
export const loadHistory = (l: ApiLocale, signal?: AbortSignal) =>
  read(l, "searchNotifications", notificationAdapters.dispatches, signal);
export const loadAttempts = (l: ApiLocale, id: string, signal?: AbortSignal) =>
  read(l, "getNotificationDeliveries", notificationAdapters.attempts, signal, {
    id,
  });
export const createTemplate = (
  l: ApiLocale,
  value: TemplateDraft,
): Promise<NotificationTemplate> =>
  write(l, "createNotificationTemplate", adaptTemplate, value);
export async function updateTemplate(
  l: ApiLocale,
  id: string,
  value: TemplateDraft,
): Promise<NotificationTemplate> {
  return (
    await apiRequest({
      operationKey: "notifications.updateNotificationTemplate",
      path: generatedOperationPath("updateNotificationTemplate", {
        path: { id },
      }),
      locale: l,
      method: "PATCH",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(value),
      idempotencyKey: crypto.randomUUID(),
      parseData: adaptTemplate,
      retryMode: "none",
    })
  ).data;
}
export const previewTemplate = (
  l: ApiLocale,
  id: string,
  locale: "ar" | "en",
  variables: Readonly<Record<string, string>>,
): Promise<Preview> =>
  write(
    l,
    "previewNotificationTemplate",
    notificationAdapters.preview,
    { locale, variables },
    { id },
  );
export const sendNotification = (
  l: ApiLocale,
  value: SendDraft,
): Promise<NotificationDispatch> =>
  write(l, "sendNotification", adaptDispatch, value);
export const retryNotification = (
  l: ApiLocale,
  id: string,
): Promise<NotificationDispatch> =>
  write(l, "retryNotificationDelivery", adaptDispatch, undefined, { id });
