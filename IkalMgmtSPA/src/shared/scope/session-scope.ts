import type { CurrentUserSession } from "@shared/auth/auth-contracts";

import {
  namedScopeSelection,
  usableScopeName,
  type CurrentScope,
} from "./current-scope";

export function currentScopeFromSession(
  session: CurrentUserSession,
): CurrentScope {
  return Object.freeze({
    company: companySelectionFromSession(session),
    legalEntity: null,
    brand: null,
    outlet: null,
    kitchen: null,
    department: null,
    salesChannel: null,
    self: null,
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
  if (
    usableScopeName(currentScope.company.label) !== null &&
    currentScope.company.labels !== undefined
  ) {
    return;
  }
  initialize({
    ...currentScope,
    company: companySelectionFromSession(session),
  });
}

function companySelectionFromSession(session: CurrentUserSession) {
  return namedScopeSelection(session.ikalCompanyId, {
    en: session.ikalCompanyNameEn ?? "",
    ar: session.ikalCompanyNameAr ?? "",
  });
}
