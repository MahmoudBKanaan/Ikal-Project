import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { Scope, type ScopeType } from "./scope-catalogue";

import {
  backendScopeTypeByKind,
  namedScopeSelection,
  type ScopeKind,
  type ScopeSelection,
  usableScopeName,
  type CurrentScope,
} from "./current-scope";

const preferredGrantTypes = [
  Scope.LegalEntity,
  Scope.Brand,
  Scope.Outlet,
  Scope.Kitchen,
  Scope.Department,
  Scope.SalesChannel,
  Scope.Self,
] as const satisfies readonly ScopeType[];

const scopeKindByType = Object.freeze(
  Object.fromEntries(
    Object.entries(backendScopeTypeByKind).map(([kind, type]) => [type, kind]),
  ) as Record<ScopeType, ScopeKind>,
);

const activeSelectionKinds = [
  "self",
  "salesChannel",
  "department",
  "kitchen",
  "outlet",
  "brand",
  "legalEntity",
] as const satisfies readonly ScopeKind[];

export function currentScopeFromSession(
  session: CurrentUserSession,
): CurrentScope {
  // This company selection is tenant/navigation context only. Authorization
  // always reads session.resolvedScopes in permission-set.ts.
  const base: CurrentScope = {
    company: companySelectionFromSession(session),
    legalEntity: null,
    brand: null,
    outlet: null,
    kitchen: null,
    department: null,
    salesChannel: null,
    self: null,
  };
  if (sessionHasCompanyGrant(session)) return Object.freeze(base);

  const preferredGrant = preferredGrantTypes
    .map((type) => session.resolvedScopes.find((scope) => scope.type === type))
    .find((scope) => scope !== undefined);
  if (preferredGrant === undefined) return Object.freeze(base);

  const kind = scopeKindByType[preferredGrant.type];
  return Object.freeze({
    ...base,
    [kind]: selectionFromSessionScope(preferredGrant),
  });
}

export function initializeCurrentScopeFromSession(
  session: CurrentUserSession,
  currentScope: CurrentScope,
  initialize: (scope: CurrentScope) => void,
): void {
  if (currentScope.company?.id !== session.ikalCompanyId) {
    initialize(currentScopeFromSession(session));
    return;
  }
  if (!currentSelectionIsAuthorized(session, currentScope)) {
    initialize(currentScopeFromSession(session));
    return;
  }
  const refreshed = {
    ...currentScope,
    company: companySelectionFromSession(session),
    ...namedGrantedSelections(session, currentScope),
  };
  const companyAlreadyNamed =
    usableScopeName(currentScope.company.label) !== null &&
    currentScope.company.labels !== undefined;
  if (companyAlreadyNamed && refreshedSelectionsEqual(currentScope, refreshed))
    return;
  initialize(refreshed);
}

function companySelectionFromSession(session: CurrentUserSession) {
  return namedScopeSelection(session.ikalCompanyId, {
    en: session.ikalCompanyNameEn ?? "",
    ar: session.ikalCompanyNameAr ?? "",
  });
}

export function sessionHasCompanyGrant(session: CurrentUserSession): boolean {
  return session.resolvedScopes.some(
    (scope) =>
      scope.type === Scope.IkalCompany &&
      scope.resourceId === session.ikalCompanyId,
  );
}

export function currentSelectionIsAuthorized(
  session: CurrentUserSession,
  currentScope: CurrentScope,
): boolean {
  if (sessionHasCompanyGrant(session)) return true;
  const active = activeSelectionKinds
    .map((kind) => ({ kind, selection: currentScope[kind] }))
    .find(({ selection }) => selection !== null && selection !== undefined);
  if (active === undefined) return false;
  const type = backendScopeTypeByKind[active.kind];
  return session.resolvedScopes.some(
    (scope) => scope.type === type && scope.resourceId === active.selection?.id,
  );
}

function namedGrantedSelections(
  session: CurrentUserSession,
  currentScope: CurrentScope,
): Partial<Record<ScopeKind, ScopeSelection | null>> {
  const replacements: Partial<Record<ScopeKind, ScopeSelection | null>> = {};
  for (const kind of activeSelectionKinds) {
    const selection = currentScope[kind];
    if (selection === null || selection === undefined) continue;
    const type = backendScopeTypeByKind[kind];
    const grant = session.resolvedScopes.find(
      (scope) => scope.type === type && scope.resourceId === selection.id,
    );
    if (grant !== undefined)
      replacements[kind] = selectionFromSessionScope(grant);
  }
  return replacements;
}

function selectionFromSessionScope(
  scope: CurrentUserSession["resolvedScopes"][number],
): ScopeSelection {
  return namedScopeSelection(scope.resourceId, {
    en: scope.nameEn ?? "",
    ar: scope.nameAr ?? "",
  });
}

function refreshedSelectionsEqual(
  current: CurrentScope,
  refreshed: CurrentScope,
): boolean {
  return activeSelectionKinds.every((kind) => {
    const left = current[kind];
    const right = refreshed[kind];
    return (
      left?.id === right?.id &&
      left?.label === right?.label &&
      left?.labels?.en === right?.labels?.en &&
      left?.labels?.ar === right?.labels?.ar
    );
  });
}
