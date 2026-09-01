import {
  scopeSelectionLabel,
  type CurrentScope,
  type ScopeKind,
} from "./current-scope";

const scopeKinds = [
  "company",
  "legalEntity",
  "brand",
  "outlet",
  "kitchen",
  "department",
  "salesChannel",
  "self",
] as const satisfies readonly ScopeKind[];

export function ActiveScopeIndicator({
  locale,
  scope,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
}) {
  const activeKind = [...scopeKinds]
    .reverse()
    .find((kind) => scope[kind] !== null && scope[kind] !== undefined);
  const activeEntry = activeKind === undefined ? null : scope[activeKind];
  const label =
    activeEntry === null || activeEntry === undefined
      ? null
      : scopeSelectionLabel(activeEntry, locale, activeKind);
  return (
    <div
      aria-label="Active scope"
      className="active-scope"
      data-active-scope-label
    >
      <span>{locale === "ar" ? "النطاق:" : "Scope:"}</span>{" "}
      <strong>
        {label !== ""
          ? label
          : locale === "ar"
            ? "لم يُحدد نطاق"
            : "No scope selected"}
      </strong>
    </div>
  );
}
