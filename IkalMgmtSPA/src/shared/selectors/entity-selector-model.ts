import type { CurrentScope } from "@shared/scope/current-scope";

export const selectorEntityKinds = Object.freeze([
  "brand",
  "legal-entity",
  "outlet",
  "kitchen",
  "department",
  "channel",
  "customer",
  "employee",
  "product",
  "file",
] as const);
export type SelectorEntityKind = (typeof selectorEntityKinds)[number];

export interface EntitySelectorOption<K extends SelectorEntityKind> {
  readonly kind: K;
  readonly id: string;
  readonly label: string;
  readonly secondaryLabel: string | null;
}

export type EntitySelectorLoader<K extends SelectorEntityKind> = (
  query: string,
  signal: AbortSignal,
) => Promise<readonly EntitySelectorOption<K>[]>;

export type EntitySelectorLoaders = {
  readonly [K in SelectorEntityKind]: EntitySelectorLoader<K>;
};

export function createEntitySelectorAdapter<K extends SelectorEntityKind>(
  kind: K,
  fields: {
    readonly id: string;
    readonly label: string;
    readonly secondaryLabel?: string;
  },
): (value: unknown) => readonly EntitySelectorOption<K>[] {
  return (value) => {
    const content = collectionContent(value);
    return Object.freeze(
      content.map((item) => {
        const record = object(item, `${kind} selector option`);
        return Object.freeze({
          kind,
          id: requiredText(record[fields.id], `${kind} id`),
          label: requiredText(record[fields.label], `${kind} label`),
          secondaryLabel:
            fields.secondaryLabel === undefined ||
            record[fields.secondaryLabel] === null ||
            record[fields.secondaryLabel] === undefined
              ? null
              : requiredText(
                  record[fields.secondaryLabel],
                  `${kind} secondary label`,
                ),
        });
      }),
    );
  };
}

export function entitySelectorQueryKey(
  kind: SelectorEntityKind,
  scope: CurrentScope,
  query: string,
  locale: "ar" | "en",
  limit: number,
) {
  if (!Number.isSafeInteger(limit) || limit < 1 || limit > 100)
    throw new TypeError("Selector limit must be between 1 and 100");
  return [
    "entity-selector",
    kind,
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    locale,
    normalizeSelectorQuery(query),
    limit,
  ] as const;
}

export function normalizeSelectorQuery(value: string): string {
  return value.normalize("NFC").trim().replace(/\s+/gu, " ");
}

function collectionContent(value: unknown): readonly unknown[] {
  if (Array.isArray(value)) return value;
  const record = object(value, "selector response");
  if (!Array.isArray(record["content"]))
    throw new TypeError("selector response content must be an array");
  return record["content"];
}

function object(value: unknown, label: string): Record<string, unknown> {
  if (typeof value !== "object" || value === null || Array.isArray(value))
    throw new TypeError(`${label} must be an object`);
  return value as Record<string, unknown>;
}

function requiredText(value: unknown, label: string): string {
  if (typeof value !== "string" || value.trim().length === 0)
    throw new TypeError(`${label} must be text`);
  return value.normalize("NFC").trim();
}
