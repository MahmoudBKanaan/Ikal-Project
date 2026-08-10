/** Small class-name joiner used by M3 primitives. */
export function classNames(
  ...parts: readonly (string | false | null | undefined)[]
): string {
  return parts.filter(Boolean).join(' ');
}
