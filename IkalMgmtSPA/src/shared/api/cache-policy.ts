import type { QueryKey } from "@tanstack/react-query";

import {
  sensitiveServerStateDefaults,
  serverStateDefaults,
} from "./server-state";

export type CacheDomain =
  | "organization"
  | "menu"
  | "orders"
  | "content"
  | "settings"
  | "pii"
  | "hr"
  | "payroll"
  | "complaints"
  | "applicants"
  | "customers"
  | "audit"
  | "security"
  | "signed-urls"
  | "sensitive-details";

const sensitiveDomains = new Set<CacheDomain>([
  "hr",
  "pii",
  "payroll",
  "complaints",
  "applicants",
  "customers",
  "audit",
  "security",
  "signed-urls",
  "sensitive-details",
]);

export function isSensitiveDomain(domain: CacheDomain): boolean {
  return sensitiveDomains.has(domain);
}

export function createDomainQueryKey(
  domain: CacheDomain,
  scopeIds: Readonly<Record<string, string | null>>,
  resource: string,
  parameters: Readonly<Record<string, string | number | boolean | null>> = {},
): QueryKey {
  return Object.freeze([
    domain,
    Object.freeze({ ...scopeIds }),
    resource,
    Object.freeze({ ...parameters }),
  ]);
}

export function cachePolicyFor(domain: CacheDomain) {
  return Object.freeze({
    ...(isSensitiveDomain(domain)
      ? sensitiveServerStateDefaults
      : serverStateDefaults),
    refetchOnWindowFocus: true,
    persistence: "forbidden" as const,
  });
}
