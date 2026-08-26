import { Scope } from "@shared/scope/scope-catalogue";

import type { AccessScopeListItem } from "./model";

export interface ScopeAssignmentResult {
  readonly userId: string;
  readonly companyId: string;
  readonly status: "ACTIVE" | "DISABLED";
}

export function adaptScopeAssignmentResult(
  value: unknown,
): ScopeAssignmentResult {
  if (!record(value)) throw new Error("Invalid scope assignment result");
  return Object.freeze({
    userId: uuid(value["id"], "id"),
    companyId: uuid(value["ikalCompanyId"], "ikalCompanyId"),
    status: enumValue(value["status"], ["ACTIVE", "DISABLED"], "status"),
  });
}

export interface ScopeAssignmentConfirmation {
  readonly userId: string;
  readonly targetCompanyId: string;
  readonly currentCompanyId: string | null;
  readonly accessScope: AccessScopeListItem;
  readonly auditAcknowledged: boolean;
  readonly companyWideBroadeningAcknowledged: boolean;
}

export function requireScopeAssignmentConfirmation(
  value: ScopeAssignmentConfirmation,
  confirm: (value: ScopeAssignmentConfirmation) => boolean,
): boolean {
  if (
    value.currentCompanyId === null ||
    value.currentCompanyId !== value.targetCompanyId ||
    value.accessScope.companyId !== value.targetCompanyId ||
    !value.auditAcknowledged
  )
    return false;
  if (
    value.accessScope.scopeType === Scope.IkalCompany &&
    !value.companyWideBroadeningAcknowledged
  )
    return false;
  return confirm(Object.freeze(value));
}

export const scopeAssignmentPolicy = Object.freeze({
  authorization: "backend-final-never-selected-ui-scope",
  actorScope: "backend-company-scope-final",
  hierarchy: "exact-scope-only-no-implicit-parent-inheritance",
  inheritedAccess: "implemented-effective-access-projection",
  conflicts: "unsupported-no-conflict-projection",
  roleAssignment: "unsupported-no-contract",
  removal: "implemented-delete-endpoint",
  auditAuthority: "backend-authoritative",
  auditAcknowledgement: "explicit-before-submit",
  companyWideBroadening: "separate-explicit-acknowledgement",
  automaticRetry: false,
  duplicateSubmission: "disable-while-pending",
  staleConflict: "reload-latest-and-require-explicit-reapply",
});

function record(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function uuid(value: unknown, field: string): string {
  if (
    typeof value !== "string" ||
    !/^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu.test(
      value,
    )
  )
    throw new Error(`Invalid ${field}`);
  return value;
}

function enumValue<T extends string>(
  value: unknown,
  allowed: readonly T[],
  field: string,
): T {
  if (typeof value !== "string" || !allowed.includes(value as T))
    throw new Error(`Invalid ${field}`);
  return value as T;
}
