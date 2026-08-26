import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { PermissionCode } from "@shared/permissions/permission-catalogue";
import {
  allows,
  type AuthorizationRequirement,
} from "@shared/permissions/permission-set";

export type PiiKind =
  "none" | "email" | "phone" | "name" | "identifier" | "address";

const revealGrant = Symbol("pii-reveal-grant");

export interface PiiRevealGrant {
  readonly [revealGrant]: true;
  readonly resourceId: string;
  readonly permission: PermissionCode;
  readonly expiresAt: number;
  readonly reason: string;
}

/**
 * Issues a short-lived presentation grant from the authoritative backend
 * session. A component cannot reveal PII by passing a boolean or token claim.
 */
export function authorizePiiReveal(input: {
  readonly session: CurrentUserSession | null;
  readonly permission: PermissionCode;
  readonly resourceId: string;
  readonly reason: string;
  readonly scope?: AuthorizationRequirement["scope"];
  readonly now?: number;
  readonly lifetimeMs?: number;
}): PiiRevealGrant | null {
  const resourceId = input.resourceId.trim();
  const reason = input.reason.trim();
  if (resourceId === "" || reason === "") return null;
  if (
    !allows(input.session, {
      permission: input.permission,
      ...(input.scope === undefined ? {} : { scope: input.scope }),
    })
  )
    return null;
  const lifetimeMs = input.lifetimeMs ?? 5 * 60_000;
  if (
    !Number.isFinite(lifetimeMs) ||
    lifetimeMs <= 0 ||
    lifetimeMs > 5 * 60_000
  )
    throw new RangeError("PII reveal grants must expire within five minutes");
  return Object.freeze({
    [revealGrant]: true as const,
    resourceId,
    permission: input.permission,
    expiresAt: (input.now ?? Date.now()) + lifetimeMs,
    reason,
  });
}

export function maskPii(value: string, kind: PiiKind): string {
  if (kind === "none" || value.length === 0) return value;
  if (kind === "email") {
    const separator = value.lastIndexOf("@");
    return separator < 1
      ? "***"
      : `${Array.from(value.slice(0, separator)).at(0) ?? "*"}***${value.slice(separator)}`;
  }
  if (kind === "phone") {
    const digits = value.replace(/\D/gu, "");
    return digits.length < 4 ? "***" : `***${digits.slice(-4)}`;
  }
  if (kind === "name") return `${Array.from(value).at(0) ?? "•"}•••`;
  if (kind === "address") return "••••••••";
  const characters = Array.from(value);
  return characters.length < 8
    ? "••••"
    : `${characters.slice(0, 4).join("")}…${characters.slice(-4).join("")}`;
}

export function presentPii(input: {
  readonly value: string;
  readonly kind: PiiKind;
  readonly resourceId: string;
  readonly grant?: PiiRevealGrant | null;
  readonly now?: number;
}): string {
  if (input.kind === "none") return input.value;
  const grant = input.grant;
  if (
    grant?.[revealGrant] === true &&
    grant.resourceId === input.resourceId &&
    grant.expiresAt > (input.now ?? Date.now())
  )
    return input.value;
  return maskPii(input.value, input.kind);
}
