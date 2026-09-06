import { parseApiResponse } from "@shared/api/contracts/api-response";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import {
  readUnknownJson,
  transportFetch,
} from "@shared/api/client/fetch-bridge";
import { defaultFeatureFlags } from "@shared/config/feature-flags";
import { isLocalDevelopmentHost } from "@shared/config/local-development-host";

export type OidcRuntimeConfig = Readonly<{
  readonly issuer: string;
  readonly managementClientId: string;
  readonly authorizationEndpoint: string;
  readonly tokenEndpoint: string;
  readonly endSessionEndpoint: string;
  readonly pkceMethod: "S256";
  readonly availableModules: readonly string[];
}>;

function nonEmpty(record: Record<string, unknown>, key: string): string {
  const value = record[key];
  if (typeof value !== "string" || value.length === 0)
    throw new TypeError(`runtimeConfig.${key} is required`);
  return value;
}

const publicClientIdPattern = /^[a-z0-9][a-z0-9._-]{2,127}$/iu;

export function parseOidcRuntimeConfig(value: unknown): OidcRuntimeConfig {
  if (typeof value !== "object" || value === null || Array.isArray(value))
    throw new TypeError("runtimeConfig must be an object");
  const source = value as Record<string, unknown>;
  const config = {
    issuer: nonEmpty(source, "issuer").replace(/\/$/u, ""),
    managementClientId: nonEmpty(source, "managementClientId"),
    authorizationEndpoint: nonEmpty(source, "authorizationEndpoint"),
    tokenEndpoint: nonEmpty(source, "tokenEndpoint"),
    endSessionEndpoint: nonEmpty(source, "endSessionEndpoint"),
    pkceMethod: source["pkceMethod"],
    availableModules: parseAvailableModules(source["availableModules"]),
  };
  if (config.pkceMethod !== "S256")
    throw new TypeError("Only PKCE S256 is accepted");
  if (!publicClientIdPattern.test(config.managementClientId))
    throw new TypeError("runtimeConfig.managementClientId is invalid");
  if ("clientSecret" in source)
    throw new TypeError(
      "Runtime configuration must not expose a client secret",
    );
  const issuer = new URL(config.issuer);
  for (const endpoint of [
    config.authorizationEndpoint,
    config.tokenEndpoint,
    config.endSessionEndpoint,
  ]) {
    const parsed = new URL(endpoint);
    if (
      parsed.origin !== issuer.origin ||
      !parsed.pathname.startsWith(`${issuer.pathname.replace(/\/$/u, "")}/`)
    )
      throw new TypeError(
        "OIDC endpoints must belong to the configured issuer",
      );
  }
  if (issuer.protocol !== "https:" && !isLocalDevelopmentHost(issuer.hostname))
    throw new TypeError(
      "OIDC issuer must use HTTPS outside local development networks",
    );
  return Object.freeze(config as OidcRuntimeConfig);
}

function parseAvailableModules(value: unknown): string[] {
  if (!Array.isArray(value))
    throw new TypeError("runtimeConfig.availableModules must be strings");
  const modules: string[] = [];
  for (const item of value) {
    if (typeof item !== "string")
      throw new TypeError("runtimeConfig.availableModules must be strings");
    const module = item.trim();
    if (
      module.length === 0 ||
      !Object.prototype.hasOwnProperty.call(defaultFeatureFlags, module)
    )
      throw new TypeError(
        "runtimeConfig.availableModules contains an unknown capability",
      );
    modules.push(module);
  }
  return Object.freeze([...new Set(modules)].sort()) as unknown as string[];
}

export async function loadOidcRuntimeConfig(
  apiBaseUrl: URL,
  fetchImplementation?: typeof fetch,
): Promise<OidcRuntimeConfig> {
  const response = await transportFetch(
    fetchImplementation,
    new URL(generatedOperationPath("getRuntimeConfig"), apiBaseUrl),
    { credentials: "omit", headers: { Accept: "application/json" } },
  );
  const parsed = parseApiResponse(
    await readUnknownJson(response),
    parseOidcRuntimeConfig,
  );
  if (!response.ok || !parsed.success)
    throw new Error("Runtime configuration unavailable");
  return parsed.data;
}

export async function loadDemoRuntimeConfig(apiBaseUrl: URL) {
  const response = await transportFetch(
    undefined,
    new URL(generatedOperationPath("getRuntimeConfig"), apiBaseUrl),
    { credentials: "omit", headers: { Accept: "application/json" } },
  );
  const parsed = parseApiResponse(await readUnknownJson(response), (value) => {
    const source = value as Record<string, unknown>;
    if (source["authenticationMode"] !== "local")
      throw new Error("A demo backend is required");
    return {
      availableModules: parseAvailableModules(source["availableModules"]),
    };
  });
  if (!response.ok || !parsed.success)
    throw new Error("Demo configuration unavailable");
  return parsed.data;
}
