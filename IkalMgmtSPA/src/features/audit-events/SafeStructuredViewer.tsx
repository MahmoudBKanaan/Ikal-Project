import type { SafeJsonValue } from "./model";

export function SafeStructuredViewer({
  value,
  label,
}: {
  readonly value: SafeJsonValue | null;
  readonly label: string;
}) {
  return (
    <section aria-label={label} className="safe-structured-viewer">
      {value === null ? <p>—</p> : <JsonNode value={value} />}
    </section>
  );
}

function JsonNode({ value }: { readonly value: SafeJsonValue }) {
  if (value === null) return <span>null</span>;
  if (
    typeof value === "string" ||
    typeof value === "number" ||
    typeof value === "boolean"
  )
    return <span>{String(value)}</span>;
  if (isSafeJsonArray(value))
    return (
      <ol>
        {value.map((item, index) => (
          <li key={index}>
            <JsonNode value={item} />
          </li>
        ))}
      </ol>
    );
  return (
    <dl>
      {Object.entries(value).map(([key, item]) => (
        <div key={key}>
          <dt>{key}</dt>
          <dd>
            <JsonNode value={item} />
          </dd>
        </div>
      ))}
    </dl>
  );
}

function isSafeJsonArray(
  value: SafeJsonValue,
): value is readonly SafeJsonValue[] {
  return Array.isArray(value);
}
