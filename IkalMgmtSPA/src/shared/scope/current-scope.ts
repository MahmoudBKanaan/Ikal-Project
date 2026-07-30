export type ScopeKind =
  "company" | "legalEntity" | "brand" | "outlet" | "kitchen";
export interface GrantedScopeChoice {
  readonly kind: ScopeKind;
  readonly id: string;
  readonly label: string;
  readonly parentId: string | null;
}
export type CurrentScope = Readonly<
  Record<ScopeKind, { readonly id: string; readonly label: string } | null>
>;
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
