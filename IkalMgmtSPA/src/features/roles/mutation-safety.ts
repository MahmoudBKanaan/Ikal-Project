export type RoleMutationAction =
  "create" | "update" | "activate" | "deactivate";

export interface RoleMutationConfirmation {
  readonly action: RoleMutationAction;
  readonly roleId: string | null;
  readonly targetCompanyId: string;
  readonly currentCompanyId: string | null;
  readonly reason: string | null;
}

export function requireRoleMutationConfirmation(
  value: RoleMutationConfirmation,
  confirm: (value: RoleMutationConfirmation) => boolean,
): boolean {
  if (
    value.currentCompanyId === null ||
    value.currentCompanyId !== value.targetCompanyId
  )
    return false;
  const reason = value.reason?.trim() ?? null;
  if (value.action === "deactivate" && !reason) return false;
  return confirm(Object.freeze({ ...value, reason }));
}

export const roleMutationPolicy = Object.freeze({
  codeAfterCreate: "immutable-backend-contract",
  duplicate: "unsupported-no-backend-operation",
  permissionAssignments: "implemented-role-detail-contract",
  automaticRetry: false,
  duplicateSubmission: "disable-while-pending",
  conflict: "reload-latest-and-require-explicit-reapply",
  dangerousChanges: "explicit-confirmation-required",
  riskClassification: "approved-high-risk-catalogue-only",
  impactPreview: "unsupported-no-backend-projection",
});
