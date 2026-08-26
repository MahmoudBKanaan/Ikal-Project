import { collectionContent } from "@shared/api/adapters/collection";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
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

export interface DevSeedManifest {
  readonly seedVersion: string;
  readonly resetGeneration: number;
  readonly aliases: readonly {
    readonly email: string;
    readonly roles: readonly string[];
  }[];
  readonly brandCodes: readonly string[];
}

export interface RuntimeCapabilitiesViewModel {
  readonly environmentIssuer: string;
  readonly availableModules: readonly string[];
}

export interface ProviderHealthViewModel {
  readonly providerId: string;
  readonly code: string;
  readonly status: "HEALTHY" | "DEGRADED" | "DISABLED";
  readonly activeAccounts: number;
  readonly errorAccounts: number;
}

export interface IntegrationHealthViewModel {
  readonly status: "UP" | "DEGRADED" | "DOWN";
  readonly environment: string;
  readonly checkedAt: string;
  readonly failedOutboxEvents: number;
  readonly deadLetterEvents: number;
  readonly failedInboxEvents: number;
  readonly providers: readonly ProviderHealthViewModel[];
}

export interface IntegrationConfigurationViewModel {
  readonly providers: readonly {
    readonly id: string;
    readonly code: string;
    readonly nameEn: string;
    readonly nameAr: string;
    readonly type: string;
    readonly status: string;
  }[];
  readonly accounts: readonly {
    readonly id: string;
    readonly providerId: string;
    readonly displayName: string;
    readonly externalAccountId: string;
    readonly credentialConfigured: boolean;
    readonly status: string;
  }[];
}

export interface OutletKitchenPrinterViewModel {
  readonly id: string;
  readonly outletId: string;
  readonly displayName: string;
  readonly host: string;
  readonly port: number;
  readonly enabled: boolean;
  readonly version: number;
  readonly updatedAt: string;
}

export interface OutletKitchenPrinterInput {
  readonly displayName: string;
  readonly host: string;
  readonly port: number;
  readonly enabled: boolean;
  readonly version: number;
}

export async function loadOutletKitchenPrinter(
  locale: ApiLocale,
  outletId: string,
  signal?: AbortSignal,
): Promise<OutletKitchenPrinterViewModel | null> {
  return (
    await apiRequest({
      operationKey: "settings.outlet-printer.read",
      path: generatedOperationPath("getOutletKitchenPrinter", {
        path: { outletId },
      }),
      locale,
      parseData: (value) =>
        value === null ? null : adaptOutletKitchenPrinter(value),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function saveOutletKitchenPrinter(
  locale: ApiLocale,
  outletId: string,
  input: OutletKitchenPrinterInput,
): Promise<OutletKitchenPrinterViewModel> {
  return (
    await apiRequest({
      operationKey: "settings.outlet-printer.save",
      path: generatedOperationPath("saveOutletKitchenPrinter", {
        path: { outletId },
      }),
      locale,
      method: "PUT",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(input),
      parseData: adaptOutletKitchenPrinter,
      retryMode: "none",
    })
  ).data;
}

function adaptOutletKitchenPrinter(
  value: unknown,
): OutletKitchenPrinterViewModel {
  const item = record(value, "outlet kitchen printer");
  const port = integer(item["port"], "printer.port");
  const version = integer(item["version"], "printer.version");
  if (typeof item["enabled"] !== "boolean" || port < 1 || port > 65535) {
    throw new Error("Invalid outlet kitchen printer");
  }
  return Object.freeze({
    id: text(item["id"], "printer.id"),
    outletId: text(item["outletId"], "printer.outletId"),
    displayName: text(item["displayName"], "printer.displayName"),
    host: text(item["host"], "printer.host"),
    port,
    enabled: item["enabled"],
    version,
    updatedAt: text(item["updatedAt"], "printer.updatedAt"),
  });
}

export type DevControlCommand =
  | { readonly action: "reset" | "outbox" }
  | { readonly action: "advance"; readonly seconds: number }
  | {
      readonly action: "fault";
      readonly provider: string;
      readonly mode: "FAIL" | "TIMEOUT" | "DEAD_LETTER";
      readonly remainingCalls: number;
      readonly reason: string;
    }
  | { readonly action: "clear-faults"; readonly provider?: string }
  | { readonly action: "deliver-message"; readonly messageId: string }
  | {
      readonly action: "fail-message";
      readonly messageId: string;
      readonly reason: string;
    };

export async function loadSettingsSession(
  locale: ApiLocale,
  signal?: AbortSignal,
): Promise<CurrentUserSession> {
  return (
    await apiRequest({
      operationKey: "settings.session.current",
      path: generatedOperationPath("current"),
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
      path: generatedOperationPath("searchNotificationTemplates", {
        query: { page: 0, size: 100 },
      }),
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

export async function loadCompanySettings(
  locale: ApiLocale,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "settings.company",
      path: generatedOperationPath("company"),
      locale,
      parseData: (value) => value as Record<string, unknown>,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadRuntimeCapabilities(
  locale: ApiLocale,
  signal?: AbortSignal,
): Promise<RuntimeCapabilitiesViewModel> {
  return (
    await apiRequest({
      operationKey: "settings.runtime-capabilities",
      path: generatedOperationPath("getRuntimeConfig"),
      locale,
      parseData: adaptRuntimeCapabilities,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadIntegrationHealth(
  locale: ApiLocale,
  signal?: AbortSignal,
): Promise<IntegrationHealthViewModel> {
  return (
    await apiRequest({
      operationKey: "settings.integrations.health",
      path: generatedOperationPath("getIntegrationProviderHealth"),
      locale,
      parseData: adaptIntegrationHealth,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadIntegrationConfiguration(
  locale: ApiLocale,
  signal?: AbortSignal,
): Promise<IntegrationConfigurationViewModel> {
  const options = signal === undefined ? {} : { signal };
  const [providers, accounts] = await Promise.all([
    apiRequest({
      operationKey: "settings.integrations.providers",
      path: generatedOperationPath("searchIntegrationProviders", {
        query: { page: 0, size: 100 },
      }),
      locale,
      parseData: (value) => adaptIntegrationCollection(value, "provider"),
      retryMode: "safe-read",
      ...options,
    }),
    apiRequest({
      operationKey: "settings.integrations.accounts",
      path: generatedOperationPath("searchIntegrationAccounts", {
        query: { page: 0, size: 100 },
      }),
      locale,
      parseData: (value) => adaptIntegrationCollection(value, "account"),
      retryMode: "safe-read",
      ...options,
    }),
  ]);
  return Object.freeze({
    providers: providers.data as IntegrationConfigurationViewModel["providers"],
    accounts: accounts.data as IntegrationConfigurationViewModel["accounts"],
  });
}

export async function revokeAllCurrentUserSessions(
  locale: ApiLocale,
): Promise<SessionRevocationResult> {
  return (
    await apiRequest({
      operationKey: "settings.session.revoke-all",
      path: generatedOperationPath("revokeAll"),
      locale,
      method: "POST",
      parseData: adaptSessionRevocation,
      retryMode: "none",
    })
  ).data;
}

export async function loadDevSeedManifest(
  locale: ApiLocale,
  signal?: AbortSignal,
): Promise<DevSeedManifest> {
  return (
    await apiRequest({
      operationKey: "settings.dev.seed-manifest",
      path: generatedOperationPath("getDevSeedManifest"),
      locale,
      parseData: adaptDevManifest,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function runDevControl(
  locale: ApiLocale,
  command: DevControlCommand,
): Promise<unknown> {
  const resolved = resolveDevCommand(command);
  return (
    await apiRequest({
      operationKey: `settings.dev.${command.action}`,
      path: resolved.path,
      locale,
      method: resolved.method,
      ...(resolved.body === undefined
        ? {}
        : {
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(resolved.body),
          }),
      parseData: (value) => value,
      retryMode: "none",
      idempotencyKey: crypto.randomUUID(),
    })
  ).data;
}

function resolveDevCommand(command: DevControlCommand): {
  readonly path: `/${string}`;
  readonly method: "POST" | "DELETE";
  readonly body?: unknown;
} {
  switch (command.action) {
    case "reset":
      return {
        path: generatedOperationPath("resetDevEnvironment"),
        method: "POST",
      };
    case "outbox":
      return { path: generatedOperationPath("runDevOutbox"), method: "POST" };
    case "advance":
      return {
        path: generatedOperationPath("advanceDevTime"),
        method: "POST",
        body: { seconds: command.seconds },
      };
    case "fault":
      return {
        path: generatedOperationPath("configureDevProviderFault"),
        method: "POST",
        body: {
          provider: command.provider,
          mode: command.mode,
          remainingCalls: command.remainingCalls,
          reason: command.reason,
        },
      };
    case "clear-faults":
      return {
        path: generatedOperationPath("clearDevProviderFaults", {
          query: { provider: command.provider },
        }),
        method: "DELETE",
      };
    case "deliver-message":
      return {
        path: generatedOperationPath("deliverDevMessage", {
          path: { id: command.messageId },
        }),
        method: "POST",
      };
    case "fail-message":
      return {
        path: generatedOperationPath("failDevMessage", {
          path: { id: command.messageId },
        }),
        method: "POST",
        body: { reason: command.reason },
      };
  }
}

function adaptRuntimeCapabilities(
  value: unknown,
): RuntimeCapabilitiesViewModel {
  const item = record(value, "runtime configuration");
  if (
    !Array.isArray(item["availableModules"]) ||
    item["availableModules"].some((entry) => typeof entry !== "string")
  ) {
    throw new Error("Invalid runtime availableModules");
  }
  return Object.freeze({
    environmentIssuer: text(item["issuer"], "runtime.issuer"),
    availableModules: Object.freeze(item["availableModules"] as string[]),
  });
}

function adaptIntegrationHealth(value: unknown): IntegrationHealthViewModel {
  const item = record(value, "integration health");
  const status = enumValue(
    item["status"],
    ["UP", "DEGRADED", "DOWN"] as const,
    "health.status",
  );
  if (!Array.isArray(item["providers"]))
    throw new Error("Invalid health.providers");
  const count = (name: string) => integer(item[name], name);
  return Object.freeze({
    status,
    environment: text(item["environment"], "health.environment"),
    checkedAt: text(item["checkedAt"], "health.checkedAt"),
    failedOutboxEvents: count("failedOutboxEvents"),
    deadLetterEvents: count("deadLetterEvents"),
    failedInboxEvents: count("failedInboxEvents"),
    providers: Object.freeze(
      item["providers"].map((value) => {
        const provider = record(value, "provider health");
        return Object.freeze({
          providerId: text(provider["providerId"], "provider.id"),
          code: text(provider["code"], "provider.code"),
          status: enumValue(
            provider["status"],
            ["HEALTHY", "DEGRADED", "DISABLED"] as const,
            "provider.status",
          ),
          activeAccounts: integer(
            provider["activeAccounts"],
            "provider.activeAccounts",
          ),
          errorAccounts: integer(
            provider["errorAccounts"],
            "provider.errorAccounts",
          ),
        });
      }),
    ),
  });
}

function adaptIntegrationCollection(
  value: unknown,
  kind: "provider" | "account",
): readonly unknown[] {
  const content = collectionContent(value);
  if (!Array.isArray(content))
    throw new Error(`Invalid integration ${kind} page`);
  return Object.freeze(
    content.map((value) => {
      const item = record(value, `integration ${kind}`);
      if (kind === "provider")
        return Object.freeze({
          id: text(item["id"], "provider.id"),
          code: text(item["code"], "provider.code"),
          nameEn: text(item["nameEn"], "provider.nameEn"),
          nameAr: text(item["nameAr"], "provider.nameAr"),
          type: text(item["type"], "provider.type"),
          status: text(item["status"], "provider.status"),
        });
      if (typeof item["credentialConfigured"] !== "boolean")
        throw new Error("Invalid credentialConfigured");
      return Object.freeze({
        id: text(item["id"], "account.id"),
        providerId: text(item["providerId"], "account.providerId"),
        displayName: text(item["displayName"], "account.displayName"),
        externalAccountId: text(
          item["externalAccountId"],
          "account.externalAccountId",
        ),
        credentialConfigured: item["credentialConfigured"],
        status: text(item["status"], "account.status"),
      });
    }),
  );
}

function integer(value: unknown, name: string): number {
  if (!Number.isInteger(value) || (value as number) < 0)
    throw new Error(`Invalid ${name}`);
  return value as number;
}

function adaptDevManifest(value: unknown): DevSeedManifest {
  const item = record(value, "dev seed manifest");
  if (
    !Number.isInteger(item["resetGeneration"]) ||
    !Array.isArray(item["aliases"]) ||
    !Array.isArray(item["brandCodes"])
  ) {
    throw new Error("Invalid dev seed manifest");
  }
  return Object.freeze({
    seedVersion: text(item["seedVersion"], "seedVersion"),
    resetGeneration: item["resetGeneration"] as number,
    aliases: Object.freeze(
      item["aliases"].map((value) => {
        const alias = record(value, "seed alias");
        return Object.freeze({
          email: text(alias["email"], "alias.email"),
          roles: Object.freeze(
            Array.isArray(alias["roles"]) ? alias["roles"].map(String) : [],
          ),
        });
      }),
    ),
    brandCodes: Object.freeze(item["brandCodes"].map(String)),
  });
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
