export type CriticalUserAction =
  "disable" | "remove-role" | "remove-scope" | "reactivate";

export interface CriticalAccessCheck {
  readonly action: CriticalUserAction;
  readonly actorUserId: string;
  readonly targetUserId: string;
  readonly backendConfirmsCriticalAdminRemains: boolean | null;
}

export interface CriticalAccessDecision {
  readonly allowed: boolean;
  readonly warning:
    | "self-lockout"
    | "critical-admin-assurance-required"
    | "high-risk-confirmation-required";
}

export function criticalAccessDecision(
  value: CriticalAccessCheck,
): CriticalAccessDecision {
  if (
    value.actorUserId === value.targetUserId &&
    ["disable", "remove-role", "remove-scope"].includes(value.action)
  ) {
    return Object.freeze({ allowed: false, warning: "self-lockout" });
  }
  if (
    ["remove-role", "remove-scope"].includes(value.action) &&
    value.backendConfirmsCriticalAdminRemains !== true
  ) {
    return Object.freeze({
      allowed: false,
      warning: "critical-admin-assurance-required",
    });
  }
  return Object.freeze({
    allowed: true,
    warning: "high-risk-confirmation-required",
  });
}
