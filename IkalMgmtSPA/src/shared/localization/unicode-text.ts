// Control and formatting characters can conceal or reorder authored content.
const UNSAFE_CONTROL_PATTERN = /[\p{Cc}\p{Cf}]/u;

export interface SafeUnicodeText {
  readonly value: string;
  readonly codePointLength: number;
}

export function normalizeUserText(
  value: string,
  maximumCodePoints: number,
): SafeUnicodeText {
  if (UNSAFE_CONTROL_PATTERN.test(value)) {
    throw new TypeError("Text contains unsupported control characters");
  }
  const normalized = value.normalize("NFC").replace(/\s+/gu, " ").trim();
  const codePointLength = Array.from(normalized).length;
  if (codePointLength > maximumCodePoints) {
    throw new RangeError("Text exceeds the maximum Unicode code-point length");
  }
  return Object.freeze({ value: normalized, codePointLength });
}

export function safeDisplayFilename(value: string): SafeUnicodeText {
  // Storage keys remain server-generated; this validates only the display name
  // already returned by the backend.
  return normalizeUserText(value, 255);
}
