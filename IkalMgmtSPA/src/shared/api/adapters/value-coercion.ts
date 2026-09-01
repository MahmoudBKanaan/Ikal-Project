export function toText(value: unknown, fallback = ""): string {
  if (typeof value === "string") return value;
  if (
    typeof value === "number" ||
    typeof value === "bigint" ||
    typeof value === "boolean"
  ) {
    return String(value);
  }
  return fallback;
}

export function toNullableText(value: unknown): string | null {
  if (value == null) return null;
  const text = toText(value);
  return text === "" && value !== "" ? null : text;
}
