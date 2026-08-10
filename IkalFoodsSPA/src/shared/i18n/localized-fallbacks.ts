export type ValidationFallback =
  | 'validation.required'
  | 'validation.invalidEmail'
  | 'validation.invalidPhone'
  | 'validation.invalidFile'
  | 'validation.fallback';

export type NetworkState = 'loading' | 'offline' | 'retry' | 'stale' | 'unavailable' | 'error';

const validationKeys: Readonly<Record<string, ValidationFallback>> = {
  INVALID_EMAIL: 'validation.invalidEmail',
  INVALID_FILE: 'validation.invalidFile',
  INVALID_PHONE: 'validation.invalidPhone',
  REQUIRED: 'validation.required',
  // Backend Bean Validation / stable field codes (uppercased before lookup).
  NOTBLANK: 'validation.required',
  NOTNULL: 'validation.required',
  NOTEMPTY: 'validation.required',
  EMAIL: 'validation.invalidEmail',
  EMAILFORMAT: 'validation.invalidEmail',
  PHONE: 'validation.invalidPhone',
  PATTERN: 'validation.invalidPhone',
  SIZE: 'validation.invalidFile',
  FILESIZE: 'validation.invalidFile',
  CONTENTTYPE: 'validation.invalidFile',
};

export function validationFallbackKey(code: unknown): ValidationFallback {
  return typeof code === 'string' && validationKeys[code]
    ? validationKeys[code]
    : 'validation.fallback';
}

export function networkStateKey(state: NetworkState): `network.${NetworkState}` {
  return `network.${state}`;
}
