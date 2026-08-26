import { Scope, type ScopeType } from "./scope-catalogue";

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
  readonly labels?: Readonly<{ en: string; ar: string }>;
}

const OPAQUE_SCOPE_ID =
  /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu;

const scopeKindFallback = Object.freeze({
  company: Object.freeze({ en: "Company", ar: "الشركة" }),
  legalEntity: Object.freeze({ en: "Legal entity", ar: "الكيان القانوني" }),
  brand: Object.freeze({ en: "Brand", ar: "العلامة" }),
  outlet: Object.freeze({ en: "Outlet", ar: "الفرع" }),
  kitchen: Object.freeze({ en: "Kitchen", ar: "المطبخ" }),
  department: Object.freeze({ en: "Department", ar: "القسم" }),
  salesChannel: Object.freeze({ en: "Sales channel", ar: "قناة البيع" }),
  self: Object.freeze({ en: "Self", ar: "الحساب" }),
} as const);

export function usableScopeName(
  value: string | null | undefined,
): string | null {
  if (typeof value !== "string") return null;
  const trimmed = value.trim();
  if (trimmed.length === 0 || OPAQUE_SCOPE_ID.test(trimmed)) return null;
  return trimmed;
}

export function namedScopeSelection(
  id: string,
  name: Readonly<{ en: string; ar: string | null }>,
): ScopeSelection {
  const en = usableScopeName(name.en);
  const ar = usableScopeName(name.ar);
  const displayEn = en ?? ar ?? id;
  const displayAr = ar ?? en ?? id;
  return Object.freeze({
    id,
    label: displayEn,
    labels: Object.freeze({ en: displayEn, ar: displayAr }),
  });
}

export function scopeSelectionLabel(
  selection: ScopeSelection,
  locale: "ar" | "en",
  kind?: ScopeKind,
): string {
  const localized =
    locale === "ar"
      ? usableScopeName(selection.labels?.ar)
      : usableScopeName(selection.labels?.en);
  const fallbackLocale =
    locale === "ar"
      ? usableScopeName(selection.labels?.en)
      : usableScopeName(selection.labels?.ar);
  const stored = usableScopeName(selection.label);
  if (localized !== null) return localized;
  if (fallbackLocale !== null) return fallbackLocale;
  if (stored !== null) return stored;
  if (kind !== undefined) return scopeKindFallback[kind][locale];
  return locale === "ar" ? "النطاق" : "Scope";
}

export const backendScopeTypeByKind = Object.freeze({
  company: Scope.IkalCompany,
  legalEntity: Scope.LegalEntity,
  brand: Scope.Brand,
  outlet: Scope.Outlet,
  kitchen: Scope.Kitchen,
  department: Scope.Department,
  salesChannel: Scope.SalesChannel,
  self: Scope.Self,
} as const satisfies Record<ScopeKind, ScopeType>);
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
