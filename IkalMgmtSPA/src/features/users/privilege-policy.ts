import { Permission } from "@shared/permissions/permission-catalogue";

const technicalRoleCodes = new Set([
  Permission.SystemAdmin,
  "dev_super_admin",
  "dev.full.access",
]);

const unrelatedHrFinancePrefixes = [
  "hr.",
  "payroll.",
  "accounting.",
  "finance.",
] as const;

export function isTechnicalRoleCode(code: string): boolean {
  return technicalRoleCodes.has(code.trim().toLowerCase());
}

export function isUnrelatedHrOrFinancePermission(code: string): boolean {
  const normalized = code.trim().toLowerCase();
  return unrelatedHrFinancePrefixes.some((prefix) =>
    normalized.startsWith(prefix),
  );
}

export function technicalRoleWouldImplyUnrelatedHrFinance(
  roleCode: string,
  permissionCodes: readonly string[],
): boolean {
  return (
    isTechnicalRoleCode(roleCode) &&
    permissionCodes.some(isUnrelatedHrOrFinancePermission)
  );
}

export function highPrivilegeAssignmentConsequence(
  locale: "ar" | "en",
): string {
  return locale === "ar"
    ? "تعيين صلاحية عالية المخاطر يُراجع ويُسجل. أدوار النظام التقنية لا تمنح موارد بشرية أو رواتب أو مالية."
    : "This is a high-privilege change and is audited. Technical roles do not grant HR, payroll, or finance access.";
}
