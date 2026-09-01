import { loadBrandChoices } from "@features/brand-selector/api";
import { loadBranchChoices } from "@features/branch-selector/api";
import { loadLegalEntityChoices } from "@features/legal-entity-selector/api";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import {
  namedScopeSelection,
  type CurrentScope,
} from "@shared/scope/current-scope";
import { Scope } from "@shared/scope/scope-catalogue";
import {
  currentScopeFromSession,
  sessionHasCompanyGrant,
} from "@shared/scope/session-scope";
import type { SelectedScopeIds } from "./scope-preference";

export async function rehydrateCurrentScope(
  locale: "ar" | "en",
  session: CurrentUserSession,
  ids: SelectedScopeIds,
  signal?: AbortSignal,
): Promise<CurrentScope> {
  const authorizedFallback = currentScopeFromSession(session);
  const companyScope: CurrentScope = Object.freeze({
    ...authorizedFallback,
    legalEntity: null,
    brand: null,
    outlet: null,
    kitchen: null,
    department: null,
    salesChannel: null,
    self: null,
  });
  if (ids.companyId !== null && ids.companyId !== session.ikalCompanyId)
    return authorizedFallback;
  if (!selectedCoreScopeIsAuthorized(session, ids)) return authorizedFallback;
  if (!sessionHasCompanyGrant(session))
    return directGrantedScope(session, ids) ?? authorizedFallback;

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
    if (entity === undefined) return authorizedFallback;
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
    if (selectedBrand === undefined) return authorizedFallback;
    if (legalEntity !== null && selectedBrand.legalEntityId !== legalEntity.id)
      return authorizedFallback;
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
    if (selectedOutlet === undefined) return authorizedFallback;
    if (brand !== null && selectedOutlet.brandId !== brand.id)
      return authorizedFallback;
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

function directGrantedScope(
  session: CurrentUserSession,
  ids: SelectedScopeIds,
): CurrentScope | null {
  const selected = [
    { type: Scope.Kitchen, kind: "kitchen", id: ids.kitchenId },
    { type: Scope.Outlet, kind: "outlet", id: ids.outletId },
    { type: Scope.Brand, kind: "brand", id: ids.brandId },
    {
      type: Scope.LegalEntity,
      kind: "legalEntity",
      id: ids.legalEntityId,
    },
  ] as const;
  for (const candidate of selected) {
    if (candidate.id === null) continue;
    const grant = session.resolvedScopes.find(
      (scope) =>
        scope.type === candidate.type && scope.resourceId === candidate.id,
    );
    if (grant === undefined) continue;
    return Object.freeze({
      ...currentScopeFromSession({ ...session, resolvedScopes: [] }),
      [candidate.kind]: namedScopeSelection(grant.resourceId, {
        en: grant.nameEn ?? "",
        ar: grant.nameAr ?? "",
      }),
    });
  }
  return null;
}

function selectedCoreScopeIsAuthorized(
  session: CurrentUserSession,
  ids: SelectedScopeIds,
): boolean {
  if (sessionHasCompanyGrant(session)) return true;
  const selected = [
    { type: Scope.Kitchen, id: ids.kitchenId },
    { type: Scope.Outlet, id: ids.outletId },
    { type: Scope.Brand, id: ids.brandId },
    { type: Scope.LegalEntity, id: ids.legalEntityId },
  ].find(({ id }) => id !== null);
  if (selected === undefined) return false;
  return session.resolvedScopes.some(
    (scope) => scope.type === selected.type && scope.resourceId === selected.id,
  );
}
