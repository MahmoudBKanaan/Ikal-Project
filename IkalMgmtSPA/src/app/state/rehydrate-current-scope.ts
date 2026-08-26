import { loadBrandChoices } from "@features/brand-selector/api";
import { loadBranchChoices } from "@features/branch-selector/api";
import { loadLegalEntityChoices } from "@features/legal-entity-selector/api";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import {
  namedScopeSelection,
  type CurrentScope,
} from "@shared/scope/current-scope";
import { currentScopeFromSession } from "@shared/scope/session-scope";
import type { SelectedScopeIds } from "./scope-preference";

export async function rehydrateCurrentScope(
  locale: "ar" | "en",
  session: CurrentUserSession,
  ids: SelectedScopeIds,
  signal?: AbortSignal,
): Promise<CurrentScope> {
  const companyScope = currentScopeFromSession(session);
  if (ids.companyId !== null && ids.companyId !== session.ikalCompanyId)
    return companyScope;

  let legalEntity: CurrentScope["legalEntity"] = null;
  let brand: CurrentScope["brand"] = null;
  let outlet: CurrentScope["outlet"] = null;
  let kitchen: CurrentScope["kitchen"] = null;

  if (ids.legalEntityId !== null) {
    const entities = await loadLegalEntityChoices(
      locale,
      session.ikalCompanyId,
      signal,
    );
    const entity = entities.find(
      (candidate) =>
        candidate.id === ids.legalEntityId && candidate.status === "ACTIVE",
    );
    if (entity === undefined) return companyScope;
    legalEntity = namedScopeSelection(entity.id, entity.name);
  }

  if (ids.brandId !== null) {
    const brands = await loadBrandChoices(
      locale,
      session.ikalCompanyId,
      legalEntity?.id ?? null,
      signal,
    );
    const selectedBrand = brands.find(
      (candidate) =>
        candidate.id === ids.brandId && candidate.status === "ACTIVE",
    );
    if (selectedBrand === undefined) return { ...companyScope, legalEntity };
    if (legalEntity !== null && selectedBrand.legalEntityId !== legalEntity.id)
      return companyScope;
    legalEntity = namedScopeSelection(
      selectedBrand.legalEntityId,
      selectedBrand.legalEntityName,
    );
    brand = namedScopeSelection(selectedBrand.id, selectedBrand.name);
  }

  if (ids.outletId !== null || ids.kitchenId !== null) {
    const choices = await loadBranchChoices(
      locale,
      session.ikalCompanyId,
      brand?.id ?? null,
      signal,
    );
    const selectedKitchen =
      ids.kitchenId === null
        ? undefined
        : choices.kitchens.find(
            (candidate) =>
              candidate.id === ids.kitchenId && candidate.status === "ACTIVE",
          );
    const outletId = ids.outletId ?? selectedKitchen?.outletId ?? null;
    const selectedOutlet = choices.outlets.find(
      (candidate) => candidate.id === outletId && candidate.status === "ACTIVE",
    );
    if (selectedOutlet === undefined)
      return { ...companyScope, legalEntity, brand };
    if (brand !== null && selectedOutlet.brandId !== brand.id)
      return { ...companyScope, legalEntity, brand };
    legalEntity = namedScopeSelection(
      selectedOutlet.legalEntityId,
      selectedOutlet.legalEntityName,
    );
    brand = namedScopeSelection(
      selectedOutlet.brandId,
      selectedOutlet.brandName,
    );
    outlet = namedScopeSelection(selectedOutlet.id, selectedOutlet.name);
    if (
      selectedKitchen?.outletId === selectedOutlet.id &&
      selectedKitchen.brandId === selectedOutlet.brandId
    ) {
      kitchen = namedScopeSelection(selectedKitchen.id, selectedKitchen.name);
    }
  }

  return Object.freeze({
    ...companyScope,
    legalEntity,
    brand,
    outlet,
    kitchen,
  });
}
