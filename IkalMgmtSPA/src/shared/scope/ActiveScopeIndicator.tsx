import type { CurrentScope } from "./current-scope";

export function ActiveScopeIndicator({
  scope,
}: {
  readonly scope: CurrentScope;
}) {
  const labels = Object.values(scope)
    .filter((entry) => entry !== null)
    .map((entry) => entry.label);
  return (
    <div aria-label="Active scope" className="active-scope">
      <span>Scope:</span>{" "}
      <strong>{labels.join(" / ") || "No scope selected"}</strong>
    </div>
  );
}
