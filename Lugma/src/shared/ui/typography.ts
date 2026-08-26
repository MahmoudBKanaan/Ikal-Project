export const APP_FONT_FAMILIES = {
  arabic: 'SadaRegular',
  latin: 'GirlsMarks',
} as const;

const ARABIC_CHARACTER_PATTERN = /[\u0600-\u06ff\u0750-\u077f\u08a0-\u08ff]/;

export function containsArabicText(value: unknown): boolean {
  if (typeof value === 'string' || typeof value === 'number') {
    return ARABIC_CHARACTER_PATTERN.test(String(value));
  }
  if (Array.isArray(value)) return value.some(containsArabicText);
  return false;
}
