import {
  namedScopeSelection,
  type CurrentScope,
} from "@shared/scope/current-scope";
import type { BrandOptionViewModel } from "./model";

const BRAND_PREFERENCE_KEY = "ikal-ifm.preference.brand-id";

export function writeBrandPreference(
  brandId: string | null,
  storage: Pick<Storage, "setItem" | "removeItem"> = localStorage,
): void {
  if (brandId === null) storage.removeItem(BRAND_PREFERENCE_KEY);
  else storage.setItem(BRAND_PREFERENCE_KEY, brandId);
}

export async function selectAuthorizedBrand({
  brand,
  currentScope,
  changeScope,
  storage = localStorage,
}: {
  readonly brand: BrandOptionViewModel;
  readonly currentScope: CurrentScope;
  readonly changeScope: (scope: CurrentScope) => Promise<void>;
  readonly storage?: Pick<Storage, "setItem" | "removeItem">;
}): Promise<void> {
  if (
    brand.status !== "ACTIVE" ||
    brand.companyId !== currentScope.company?.id
  ) {
    throw new Error("Brand is inactive or outside the active company scope");
  }
  await changeScope({
    company: currentScope.company,
    legalEntity: namedScopeSelection(
      brand.legalEntityId,
      brand.legalEntityName,
    ),
    brand: namedScopeSelection(brand.id, brand.name),
    outlet: null,
    kitchen: null,
    department: null,
    salesChannel: null,
    self: null,
  });
  writeBrandPreference(brand.id, storage);
}
