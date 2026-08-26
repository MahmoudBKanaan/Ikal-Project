import {
  namedScopeSelection,
  type CurrentScope,
} from "@shared/scope/current-scope";
import type { OutletOptionViewModel } from "./model";

export async function selectBranchScope({
  outlet,
  currentScope,
  changeScope,
}: {
  readonly outlet: OutletOptionViewModel;
  readonly currentScope: CurrentScope;
  readonly changeScope: (scope: CurrentScope) => Promise<void>;
}): Promise<void> {
  if (
    outlet.status !== "ACTIVE" ||
    outlet.companyId !== currentScope.company?.id
  ) {
    throw new Error("Outlet is inactive or outside the active scope");
  }
  await changeScope({
    company: currentScope.company,
    legalEntity: namedScopeSelection(
      outlet.legalEntityId,
      outlet.legalEntityName,
    ),
    brand: namedScopeSelection(outlet.brandId, outlet.brandName),
    outlet: namedScopeSelection(outlet.id, outlet.name),
    kitchen: null,
    department: null,
    salesChannel: null,
    self: null,
  });
}
