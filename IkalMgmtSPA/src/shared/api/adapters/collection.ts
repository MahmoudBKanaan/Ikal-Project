export function collectionContent(value: unknown): unknown {
  if (Array.isArray(value)) return value;
  if (typeof value !== "object" || value === null) return value;
  const content = (value as Record<string, unknown>)["content"];
  return Array.isArray(content) ? content : value;
}
