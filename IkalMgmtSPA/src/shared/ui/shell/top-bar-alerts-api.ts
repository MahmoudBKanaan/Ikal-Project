import {
  parseUtcInstant,
  type UtcInstant,
} from "@shared/api/adapters/date-time";
import {
  generatedOperationPath,
  type GeneratedSchema,
} from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";

export interface TopBarAlertSummary {
  readonly count: number;
  readonly generatedAt: UtcInstant;
}

export interface TopBarAlertItem {
  readonly id: string;
  readonly eventType: string;
  readonly riskLevel: string;
  readonly createdAt: UtcInstant;
}

type DashboardContract = GeneratedSchema<"DashboardResponse">;

export function adaptTopBarAlertSummary(value: unknown): TopBarAlertSummary {
  if (typeof value !== "object" || value === null || Array.isArray(value)) {
    throw new TypeError("alert summary must be an object");
  }
  const record = value as DashboardContract;
  const count = record.unresolvedSecurityAlerts;
  if (typeof count !== "number" || !Number.isSafeInteger(count) || count < 0) {
    throw new TypeError("alert summary count must be a non-negative integer");
  }
  return Object.freeze({
    count,
    generatedAt: parseUtcInstant(record.generatedAt),
  });
}

export function adaptTopBarAlertList(
  value: unknown,
): readonly TopBarAlertItem[] {
  if (!Array.isArray(value)) throw new TypeError("alert list must be an array");
  return Object.freeze(value.map(adaptTopBarAlertItem));
}

export function adaptTopBarAlertItem(value: unknown): TopBarAlertItem {
  if (typeof value !== "object" || value === null || Array.isArray(value)) {
    throw new TypeError("alert item must be an object");
  }
  const record = value as GeneratedSchema<"SecurityAlertPreviewResponse">;
  const id = requiredText(record.id, "alert.id");
  // PostgreSQL and java.util.UUID accept every canonical hexadecimal UUID,
  // including deterministic IDs that do not encode RFC version bits.
  if (!isCanonicalUuid(id)) {
    throw new TypeError("alert.id must be a UUID");
  }
  return Object.freeze({
    id,
    eventType: requiredText(record.eventType, "alert.eventType"),
    riskLevel: requiredText(record.riskLevel, "alert.riskLevel"),
    createdAt: parseUtcInstant(record.createdAt),
  });
}

function isCanonicalUuid(value: string): boolean {
  const segments = value.split("-");
  const lengths = [8, 4, 4, 4, 12] as const;
  return (
    segments.length === lengths.length &&
    segments.every(
      (segment, index) =>
        segment.length === lengths[index] && isHexadecimal(segment),
    )
  );
}

function isHexadecimal(value: string): boolean {
  for (let index = 0; index < value.length; index += 1) {
    const code = value.toLowerCase().charCodeAt(index);
    if (!((code >= 48 && code <= 57) || (code >= 97 && code <= 102))) {
      return false;
    }
  }
  return true;
}

function requiredText(value: unknown, name: string): string {
  if (typeof value !== "string" || value.trim() === "") {
    throw new TypeError(`${name} must be a non-empty string`);
  }
  return value;
}

/**
 * Security alerts are company-wide. The selected business scope is deliberately
 * omitted so a brand/outlet selection cannot hide unresolved company alerts.
 */
export async function loadTopBarAlertSummary(
  locale: ApiLocale,
  signal?: AbortSignal,
): Promise<TopBarAlertSummary> {
  return (
    await apiRequest({
      operationKey: "dashboard.alert-summary",
      path: generatedOperationPath("getManagementDashboard"),
      locale,
      parseData: adaptTopBarAlertSummary,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadRecentTopBarAlerts(
  locale: ApiLocale,
  signal?: AbortSignal,
): Promise<readonly TopBarAlertItem[]> {
  return (
    await apiRequest({
      operationKey: "audit.security-events.alerts",
      path: generatedOperationPath("listUnresolvedSecurityAlerts"),
      locale,
      parseData: adaptTopBarAlertList,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function resolveTopBarAlert(
  locale: ApiLocale,
  id: string,
  reason: string,
): Promise<TopBarAlertItem> {
  return (
    await apiRequest({
      operationKey: "audit.security-events.alerts.resolve",
      path: generatedOperationPath("resolveSecurityEvent", { path: { id } }),
      locale,
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ reason }),
      parseData: adaptTopBarAlertItem,
      retryMode: "none",
    })
  ).data;
}
