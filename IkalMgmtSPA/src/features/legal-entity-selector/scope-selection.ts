import {
  namedScopeSelection,
  type CurrentScope,
} from "@shared/scope/current-scope";
import type { LegalEntityOptionViewModel } from "./model";

export async function selectLegalEntityScope({
  entity,
  companyWideAllowed,
  currentScope,
  changeScope,
}: {
  readonly entity: LegalEntityOptionViewModel | null;
  readonly companyWideAllowed: boolean;
  readonly currentScope: CurrentScope;
  readonly changeScope: (scope: CurrentScope) => Promise<void>;
}): Promise<void> {
  if (currentScope.company === null) {
    throw new Error("A company scope is required");
  }
  if (entity === null) {
    if (!companyWideAllowed) {
      throw new Error("Company-wide legal-entity scope is not authorized");
    }
  } else if (
    entity.status !== "ACTIVE" ||
    entity.companyId !== currentScope.company.id
  ) {
    throw new Error("Legal entity is inactive or outside the company scope");
  }

  await changeScope({
    company: currentScope.company,
    legalEntity:
      entity === null ? null : namedScopeSelection(entity.id, entity.name),
    brand: null,
    outlet: null,
    kitchen: null,
    department: null,
    salesChannel: null,
    self: null,
  });
}
