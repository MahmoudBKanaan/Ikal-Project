export interface BranchSelectorReadPlan {
  readonly loadOutlets: boolean;
  readonly loadKitchens: boolean;
  readonly loadBrandKitchenAssignments: boolean;
}

export function branchSelectorReadPlan(
  effectivePermissions: ReadonlySet<string>,
  assignmentReadContractAvailable = false,
): BranchSelectorReadPlan {
  const canReadKitchens = effectivePermissions.has("kitchen.read");
  return Object.freeze({
    loadOutlets: effectivePermissions.has("outlet.read"),
    loadKitchens: canReadKitchens,
    loadBrandKitchenAssignments:
      canReadKitchens && assignmentReadContractAvailable,
  });
}
