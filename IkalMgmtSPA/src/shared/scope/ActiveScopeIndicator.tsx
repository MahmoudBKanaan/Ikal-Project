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
  const labels = scopeKinds.flatMap((kind) => {
    const entry = scope[kind];
    return entry === null || entry === undefined
      ? []
      : [scopeSelectionLabel(entry, locale, kind)];
  });
  return (
    <div
      aria-label="Active scope"
      className="active-scope"
      data-active-scope-label
    >
      <span>{locale === "ar" ? "النطاق:" : "Scope:"}</span>{" "}
      <strong>
        {labels.join(" / ") ||
          (locale === "ar" ? "لم يُحدد نطاق" : "No scope selected")}
      </strong>
    </div>
  );
}
