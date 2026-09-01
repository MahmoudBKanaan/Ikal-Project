import type { SafeJsonValue } from "./model";
import { isCanonicalPostgresUuid } from "@shared/api/adapters/postgres-uuid";

export function SafeStructuredViewer({
  value,
  label,
  locale = "en",
  references = {},
}: {
  readonly value: SafeJsonValue | null;
  readonly label: string;
  readonly locale?: "ar" | "en";
  readonly references?: Readonly<Record<string, string>>;
}) {
  return (
    <section aria-label={label} className="safe-structured-viewer">
      {value === null ? (
        <p>—</p>
      ) : (
        <JsonNode locale={locale} references={references} value={value} />
      )}
    </section>
  );
}

function JsonNode({
  value,
  locale,
  references,
}: {
  readonly value: SafeJsonValue;
  readonly locale: "ar" | "en";
  readonly references: Readonly<Record<string, string>>;
}) {
  if (value === null) return <span>null</span>;
  if (typeof value === "string") {
    if (isCanonicalPostgresUuid(value))
      return (
        <span>
          {references[value] ??
            (locale === "ar" ? "سجل مرتبط" : "Related record")}
        </span>
      );
    return <span>{value}</span>;
  }
  if (typeof value === "number" || typeof value === "boolean")
    return <span>{String(value)}</span>;
  if (isSafeJsonArray(value))
    return (
      <ol>
        {value.map((item, index) => (
          <li key={index}>
            <JsonNode locale={locale} references={references} value={item} />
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
            <JsonNode locale={locale} references={references} value={item} />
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
