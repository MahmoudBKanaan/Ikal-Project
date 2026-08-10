export type UserMutationAction =
  | "provision"
  | "update"
  | "reactivate"
  | "disable"
  | "assign-role"
  | "assign-scope";

export interface UserMutationConfirmation {
  readonly action: UserMutationAction;
  readonly userId: string | null;
  readonly targetCompanyId: string;
  readonly currentCompanyId: string | null;
  readonly reason: string | null;
}

export function requireUserMutationConfirmation(
  value: UserMutationConfirmation,
  confirm: (value: UserMutationConfirmation) => boolean,
): boolean {
  if (
    value.currentCompanyId === null ||
    value.currentCompanyId !== value.targetCompanyId
  )
    return false;
  const reason = value.reason?.trim() ?? null;
  if (value.action === "disable" && !reason) return false;
  return confirm(Object.freeze({ ...value, reason }));
}

export const usersMutationPolicy = Object.freeze({
  automaticRetry: false,
  duplicateSubmission: "disable-while-pending",
  conflict: "reload-latest-and-require-explicit-reapply",
  authorization: "backend-final",
  audit: "backend-authoritative",
  invitation: "unsupported-no-contract",
  effectiveAccessPreview: "implemented-server-projection",
  selfDisable: "blocked-by-ui-and-backend",
  lastCriticalAdminRemoval: "blocked-until-backend-assurance",
});
