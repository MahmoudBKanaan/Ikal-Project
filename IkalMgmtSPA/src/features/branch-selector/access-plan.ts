import { Permission } from "@shared/permissions/permission-catalogue";

export interface BranchSelectorReadPlan {
  readonly loadOutlets: boolean;
  readonly loadKitchens: boolean;
  readonly loadBrandKitchenAssignments: boolean;
}

export function branchSelectorReadPlan(
  effectivePermissions: ReadonlySet<string>,
  assignmentReadContractAvailable = false,
): BranchSelectorReadPlan {
  const canReadKitchens = effectivePermissions.has(Permission.KitchenRead);
  return Object.freeze({
    loadOutlets: effectivePermissions.has(Permission.OutletRead),
    loadKitchens: canReadKitchens,
    loadBrandKitchenAssignments:
      canReadKitchens && assignmentReadContractAvailable,
  });
}
