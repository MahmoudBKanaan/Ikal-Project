import { collectionContent } from "@shared/api/adapters/collection";
import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import {
  parseCurrentUserSession,
  type CurrentUserSession,
} from "@shared/auth/auth-contracts";

export interface NotificationTemplateViewModel {
  readonly id: string;
  readonly code: string;
  readonly titleEn: string;
  readonly titleAr: string;
  readonly channel: "IN_APP" | "EMAIL" | "SMS" | "WHATSAPP" | "PUSH";
  readonly status: "ACTIVE" | "INACTIVE";
}

export interface SessionRevocationResult {
  readonly revokedRefreshTokens: number;
  readonly revokedAt: string;
}

export async function loadSettingsSession(
  locale: ApiLocale,
  signal?: AbortSignal,
): Promise<CurrentUserSession> {
  return (
    await apiRequest({
      operationKey: "settings.session.current",
      path: "/api/v1/auth/session",
      locale,
      parseData: parseCurrentUserSession,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadNotificationTemplates(
  locale: ApiLocale,
  signal?: AbortSignal,
): Promise<readonly NotificationTemplateViewModel[]> {
  return (
    await apiRequest({
      operationKey: "settings.notification-templates.list",
      path: "/api/v1/notifications/templates?page=0&size=100",
      locale,
      parseData: (value) => {
        const content = collectionContent(value);
        if (!Array.isArray(content)) {
          throw new Error("Invalid notification template page");
        }
        return Object.freeze(content.map(adaptNotificationTemplate));
      },
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function revokeAllCurrentUserSessions(
  locale: ApiLocale,
): Promise<SessionRevocationResult> {
  return (
    await apiRequest({
      operationKey: "settings.session.revoke-all",
      path: "/api/v1/auth/session/revoke-all",
      locale,
      method: "POST",
      parseData: adaptSessionRevocation,
      retryMode: "none",
    })
  ).data;
}

function adaptNotificationTemplate(
  value: unknown,
): NotificationTemplateViewModel {
  const item = record(value, "notification template");
  return Object.freeze({
    id: text(item["id"], "template.id"),
    code: text(item["code"], "template.code"),
    titleEn: text(item["titleEn"], "template.titleEn"),
    titleAr: text(item["titleAr"], "template.titleAr"),
    channel: enumValue(
      item["channel"],
      ["IN_APP", "EMAIL", "SMS", "WHATSAPP", "PUSH"] as const,
      "template.channel",
    ),
    status: enumValue(
      item["status"],
      ["ACTIVE", "INACTIVE"] as const,
      "template.status",
    ),
  });
}

function adaptSessionRevocation(value: unknown): SessionRevocationResult {
  const item = record(value, "session revocation");
  if (!Number.isInteger(item["revokedRefreshTokens"])) {
    throw new Error("Invalid revokedRefreshTokens");
  }
  return Object.freeze({
    revokedRefreshTokens: item["revokedRefreshTokens"] as number,
    revokedAt: text(item["revokedAt"], "revokedAt"),
  });
}

function record(value: unknown, name: string): Record<string, unknown> {
  if (typeof value !== "object" || value === null || Array.isArray(value)) {
    throw new Error(`Invalid ${name}`);
  }
  return value as Record<string, unknown>;
}

function text(value: unknown, name: string): string {
  if (typeof value !== "string" || value.trim() === "") {
    throw new Error(`Invalid ${name}`);
  }
  return value;
}

function enumValue<T extends string>(
  value: unknown,
  allowed: readonly T[],
  name: string,
): T {
  if (typeof value !== "string" || !allowed.includes(value as T)) {
    throw new Error(`Invalid ${name}`);
  }
  return value as T;
}
