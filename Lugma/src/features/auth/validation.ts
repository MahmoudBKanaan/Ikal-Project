export const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
export const SAUDI_MOBILE_PATTERN = /^(?:(?:\+|00)?966|0)?5\d{8}$/;

export function normalizeSaudiMobile(value: string): string | null {
  const compact = value.replace(/[\s()-]/g, '');
  if (!SAUDI_MOBILE_PATTERN.test(compact)) return null;
  const local = compact.replace(/^(?:\+966|00966|966|0)/, '');
  return `+966${local}`;
}

export function isEmail(value: string): boolean {
  return EMAIL_PATTERN.test(value.trim());
}

export interface RegistrationValues {
  displayName: string;
  phone: string;
  email: string;
  password: string;
  consentAccepted: boolean;
}

export function isValidPassword(password: string): boolean {
  return password.length >= 8 && password.length <= 1024 && password.trim().length > 0;
}

export type RegistrationField = keyof RegistrationValues;

export function validateRegistration(values: RegistrationValues): Partial<Record<RegistrationField, string>> {
  const errors: Partial<Record<RegistrationField, string>> = {};
  if (values.displayName.trim().length < 2) errors.displayName = 'name';
  if (!normalizeSaudiMobile(values.phone)) errors.phone = 'phone';
  if (!isEmail(values.email)) errors.email = 'email';
  if (!isValidPassword(values.password)) errors.password = 'password';
  if (!values.consentAccepted) errors.consentAccepted = 'consent';
  return errors;
}
