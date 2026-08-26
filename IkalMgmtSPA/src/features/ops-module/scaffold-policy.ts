import type { OpsModuleId } from "./catalog";

/**
 * Generic CRUD remains available only for domains that do not yet have a
 * dedicated aggregate workflow. Dedicated KB domains must fail closed instead
 * of silently becoming generic management-document screens.
 */
export const temporaryOpsScaffoldModules = Object.freeze([
  "offers",
  "loyalty",
] as const satisfies readonly OpsModuleId[]);

export const retiredOpsDomainModules = Object.freeze([
  "blacklist",
  "payroll",
  "inventory",
  "purchasing",
  "waste",
  "attendance",
  "accounting",
  "notifications",
  "integrations",
  "platformOrders",
] as const satisfies readonly OpsModuleId[]);

export function mayUseTemporaryOpsScaffold(moduleId: OpsModuleId): boolean {
  return (temporaryOpsScaffoldModules as readonly OpsModuleId[]).includes(
    moduleId,
  );
}
