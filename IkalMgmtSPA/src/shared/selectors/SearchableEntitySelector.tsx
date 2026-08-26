import { useEffect, useId, useMemo, useState } from "react";
import {
  normalizeSelectorQuery,
  type EntitySelectorLoader,
  type EntitySelectorOption,
  type SelectorEntityKind,
} from "./entity-selector-model";

type SearchState<K extends SelectorEntityKind> =
  | { readonly kind: "idle" }
  | { readonly kind: "loading"; readonly query: string }
  | {
      readonly kind: "success";
      readonly query: string;
      readonly options: readonly EntitySelectorOption<K>[];
    }
  | { readonly kind: "error"; readonly query: string };

export function SearchableEntitySelector<K extends SelectorEntityKind>({
  kind,
  label,
  load,
  onSelect,
  selectedId = null,
  disabled = false,
  minimumQueryLength = 2,
  debounceMs = 250,
  renderLabel = (option) => option.label,
}: {
  readonly kind: K;
  readonly label: string;
  readonly load: EntitySelectorLoader<K>;
  readonly onSelect: (option: EntitySelectorOption<K> | null) => void;
  readonly selectedId?: string | null;
  readonly disabled?: boolean;
  readonly minimumQueryLength?: number;
  readonly debounceMs?: number;
  readonly renderLabel?: (option: EntitySelectorOption<K>) => string;
}) {
  const generatedId = useId();
  const listboxId = `${generatedId}-${kind}-options`;
  const [query, setQuery] = useState("");
  const normalizedQuery = useMemo(() => normalizeSelectorQuery(query), [query]);
  const [search, setSearch] = useState<SearchState<K>>({ kind: "idle" });
  const eligible = normalizedQuery.length >= minimumQueryLength && !disabled;

  useEffect(() => {
    if (!eligible) return;
    const controller = new AbortController();
    const timer = setTimeout(() => {
      setSearch({ kind: "loading", query: normalizedQuery });
      void load(normalizedQuery, controller.signal).then(
        (options) => {
          if (!controller.signal.aborted)
            setSearch({ kind: "success", query: normalizedQuery, options });
        },
        () => {
          if (!controller.signal.aborted)
            setSearch({ kind: "error", query: normalizedQuery });
        },
      );
    }, debounceMs);
    return () => {
      clearTimeout(timer);
      controller.abort(new DOMException("Selector superseded", "AbortError"));
    };
  }, [debounceMs, eligible, load, normalizedQuery]);

  const currentSearch =
    eligible && "query" in search && search.query === normalizedQuery
      ? search
      : ({ kind: "idle" } as const);
  const options = currentSearch.kind === "success" ? currentSearch.options : [];
  return (
    <div className="entity-selector" data-entity-kind={kind}>
      <label className="visually-hidden" htmlFor={generatedId}>
        {label}
      </label>
      <input
        aria-autocomplete="list"
        aria-controls={listboxId}
        aria-expanded={options.length > 0}
        autoComplete="off"
        className="control input"
        disabled={disabled}
        id={generatedId}
        placeholder={label}
        onChange={(event) => {
          setQuery(event.currentTarget.value);
          onSelect(null);
        }}
        role="combobox"
        type="search"
        value={query}
      />
      {currentSearch.kind === "loading" ? (
        <p aria-live="polite" role="status">
          Searching…
        </p>
      ) : null}
      {currentSearch.kind === "error" ? (
        <p role="alert">Options could not be loaded.</p>
      ) : null}
      {currentSearch.kind === "success" && options.length === 0 ? (
        <p role="status">No matching authorized options.</p>
      ) : null}
      <ul id={listboxId} role="listbox">
        {options.map((option) => (
          <li
            aria-selected={option.id === selectedId}
            key={option.id}
            onClick={() => {
              setQuery(renderLabel(option));
              onSelect(option);
            }}
            onKeyDown={(event) => {
              if (event.key === "Enter" || event.key === " ") {
                event.preventDefault();
                setQuery(renderLabel(option));
                onSelect(option);
              }
            }}
            role="option"
            tabIndex={0}
          >
            <span>{renderLabel(option)}</span>
            {option.secondaryLabel === null ? null : (
              <small>{option.secondaryLabel}</small>
            )}
          </li>
        ))}
      </ul>
    </div>
  );
}
