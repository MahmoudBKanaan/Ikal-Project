/**
 * @generated from ../contracts/scopes.json
 * Do not edit. Run `pnpm scopes:generate`.
 */
export const generatedScopeTypes = [
  "IKAL_COMPANY",
  "LEGAL_ENTITY",
  "BRAND",
  "OUTLET",
  "KITCHEN",
  "DEPARTMENT",
  "SALES_CHANNEL",
  "SELF"
] as const;

export type GeneratedScopeType = (typeof generatedScopeTypes)[number];

export const GeneratedScope = {
  IkalCompany: "IKAL_COMPANY",
  LegalEntity: "LEGAL_ENTITY",
  Brand: "BRAND",
  Outlet: "OUTLET",
  Kitchen: "KITCHEN",
  Department: "DEPARTMENT",
  SalesChannel: "SALES_CHANNEL",
  Self: "SELF",
} as const satisfies Record<string, GeneratedScopeType>;

export type GeneratedScopeName = keyof typeof GeneratedScope;
