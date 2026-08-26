import type { CurrentScope } from "@shared/scope/current-scope";

export interface SelectedScopeIds {
  readonly companyId: string | null;
  readonly legalEntityId: string | null;
  readonly brandId: string | null;
  readonly outletId: string | null;
  readonly kitchenId: string | null;
  readonly departmentId?: string | null;
  readonly salesChannelId?: string | null;
  readonly selfId?: string | null;
}

const storageKey = "ikal-ifm.session.scope-ids.v1";
const coreKeys = [
  "companyId",
  "legalEntityId",
  "brandId",
  "outletId",
  "kitchenId",
] as const;

export const emptySelectedScopeIds: SelectedScopeIds = Object.freeze({
  companyId: null,
  legalEntityId: null,
  brandId: null,
  outletId: null,
  kitchenId: null,
  departmentId: null,
  salesChannelId: null,
  selfId: null,
});

function optionalId(value: unknown): string | null {
  return typeof value === "string" && value.length > 0 && value.length <= 255
    ? value
    : null;
}

export function readScopePreference(
  storage: Pick<Storage, "getItem"> = sessionStorage,
): SelectedScopeIds {
  try {
    const raw = storage.getItem(storageKey);
    if (raw === null) return emptySelectedScopeIds;
    const parsed: unknown = JSON.parse(raw);
    if (typeof parsed !== "object" || parsed === null || Array.isArray(parsed))
      return emptySelectedScopeIds;
    const record = parsed as Record<string, unknown>;
    return Object.freeze({
      companyId: optionalId(record["companyId"]),
      legalEntityId: optionalId(record["legalEntityId"]),
      brandId: optionalId(record["brandId"]),
      outletId: optionalId(record["outletId"]),
      kitchenId: optionalId(record["kitchenId"]),
      departmentId: optionalId(record["departmentId"]),
      salesChannelId: optionalId(record["salesChannelId"]),
      selfId: optionalId(record["selfId"]),
    });
  } catch {
    return emptySelectedScopeIds;
  }
}

export function writeScopePreference(
  ids: SelectedScopeIds,
  storage: Pick<Storage, "setItem"> = sessionStorage,
): void {
  storage.setItem(storageKey, JSON.stringify(ids));
}

export function clearScopePreference(
  storage: Pick<Storage, "removeItem"> = sessionStorage,
): void {
  storage.removeItem(storageKey);
}

export function selectedScopeIds(scope: CurrentScope): SelectedScopeIds {
  return Object.freeze({
    companyId: scope.company?.id ?? null,
    legalEntityId: scope.legalEntity?.id ?? null,
    brandId: scope.brand?.id ?? null,
    outletId: scope.outlet?.id ?? null,
    kitchenId: scope.kitchen?.id ?? null,
    departmentId: scope.department?.id ?? null,
    salesChannelId: scope.salesChannel?.id ?? null,
    selfId: scope.self?.id ?? null,
  });
}

export function placeholderScope(ids: SelectedScopeIds): CurrentScope {
  const selection = (id: string | null) =>
    id === null ? null : Object.freeze({ id, label: id });
  return Object.freeze({
    company: selection(ids.companyId),
    legalEntity: selection(ids.legalEntityId),
    brand: selection(ids.brandId),
    outlet: selection(ids.outletId),
    kitchen: selection(ids.kitchenId),
    department: selection(ids.departmentId ?? null),
    salesChannel: selection(ids.salesChannelId ?? null),
    self: selection(ids.selfId ?? null),
  });
}

export function scopePreferenceStorageKey(): string {
  return storageKey;
}

export function hasPersistedCoreScope(ids: SelectedScopeIds): boolean {
  return coreKeys.some((key) => ids[key] !== null);
}
