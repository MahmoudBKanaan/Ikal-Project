export type ScopeKind =
  | "company"
  | "legalEntity"
  | "brand"
  | "outlet"
  | "kitchen"
  | "department"
  | "salesChannel"
  | "self";

type CoreScopeKind = "company" | "legalEntity" | "brand" | "outlet" | "kitchen";
type ExtendedScopeKind = "department" | "salesChannel" | "self";
export interface ScopeSelection {
  readonly id: string;
  readonly label: string;
}

export const backendScopeTypeByKind = Object.freeze({
  company: "IKAL_COMPANY",
  legalEntity: "LEGAL_ENTITY",
  brand: "BRAND",
  outlet: "OUTLET",
  kitchen: "KITCHEN",
  department: "DEPARTMENT",
  salesChannel: "SALES_CHANNEL",
  self: "SELF",
} as const);
export interface GrantedScopeChoice {
  readonly kind: ScopeKind;
  readonly id: string;
  readonly label: string;
  readonly parentId: string | null;
}
export type CurrentScope = Readonly<
  Record<CoreScopeKind, ScopeSelection | null> &
    Partial<Record<ExtendedScopeKind, ScopeSelection | null>>
>;

/**
 * Appends extended scope dimensions only when at least one is selected. This
 * preserves stable legacy keys for the common five-level scope while ensuring
 * department, sales-channel, and self selections can never share cache data.
 */
export function extendedScopeQueryDimensions(
  scope: CurrentScope,
): readonly [] | readonly [string | null, string | null, string | null] {
  const departmentId = scope.department?.id ?? null;
  const salesChannelId = scope.salesChannel?.id ?? null;
  const selfId = scope.self?.id ?? null;
  return departmentId === null && salesChannelId === null && selfId === null
    ? []
    : [departmentId, salesChannelId, selfId];
}
export function grantedChildren(
  grants: readonly GrantedScopeChoice[],
  kind: ScopeKind,
  parentId: string | null,
): readonly GrantedScopeChoice[] {
  return Object.freeze(
    grants.filter(
      (grant) => grant.kind === kind && grant.parentId === parentId,
    ),
  );
}
export function isGrantedScope(
  grants: readonly GrantedScopeChoice[],
  kind: ScopeKind,
  id: string,
): boolean {
  return grants.some((grant) => grant.kind === kind && grant.id === id);
}
