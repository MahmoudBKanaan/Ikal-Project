import type { CurrentScope } from "@shared/scope/current-scope";
import type { KitchenOptionViewModel, OutletOptionViewModel } from "./model";

export async function selectBranchScope({
  outlet,
  kitchen,
  currentScope,
  changeScope,
}: {
  readonly outlet: OutletOptionViewModel;
  readonly kitchen: KitchenOptionViewModel | null;
  readonly currentScope: CurrentScope;
  readonly changeScope: (scope: CurrentScope) => Promise<void>;
}): Promise<void> {
  if (
    outlet.status !== "ACTIVE" ||
    outlet.companyId !== currentScope.company?.id ||
    (currentScope.brand !== null && outlet.brandId !== currentScope.brand.id)
  ) {
    throw new Error("Outlet is inactive or outside the active scope");
  }
  if (
    kitchen !== null &&
    (kitchen.status !== "ACTIVE" ||
      kitchen.companyId !== outlet.companyId ||
      kitchen.outletId !== outlet.id)
  ) {
    throw new Error("Kitchen is inactive or outside the selected outlet");
  }
  await changeScope({
    company: currentScope.company,
    legalEntity:
      currentScope.legalEntity?.id === outlet.legalEntityId
        ? currentScope.legalEntity
        : null,
    brand: currentScope.brand,
    outlet: { id: outlet.id, label: outlet.name.en },
    kitchen:
      kitchen === null ? null : { id: kitchen.id, label: kitchen.name.en },
    department: null,
    salesChannel: null,
  });
}
