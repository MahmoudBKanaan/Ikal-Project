import { useState } from "react";

export function textValue(data: FormData, key: string): string {
  const value = data.get(key);
  return typeof value === "string" ? value.trim() : "";
}

export function optionalText(data: FormData, key: string): string | null {
  const value = textValue(data, key);
  return value.length === 0 ? null : value;
}

export function useSearchQuery() {
  const [query, setQuery] = useState("");
  return {
    query,
    setQuery,
    matches(haystack: readonly (string | null | undefined)[]): boolean {
      const needle = query.trim().toLocaleLowerCase();
      if (needle.length === 0) return true;
      return haystack.some((value) =>
        (value ?? "").toLocaleLowerCase().includes(needle),
      );
    },
  };
}
