import { validationFallbackKey, type ValidationFallback } from '@shared/i18n/localized-fallbacks';

import type { NormalizedApiError, NormalizedFieldError } from './envelope';
import type { PublicApiFailure } from './public-result';

export type BoundFieldError = Readonly<{
  field: string;
  code: string;
  /** i18n key under the `validation.*` catalog — never raw stack/internal text. */
  messageKey: ValidationFallback;
}>;

export type BoundBusinessError = Readonly<{
  code: string;
  messageKey: ValidationFallback;
}>;

export type FormValidationBinding = Readonly<{
  fieldErrors: readonly BoundFieldError[];
  /** Field-name → binding for react-hook-form `setError` loops. */
  fieldErrorMap: Readonly<Record<string, BoundFieldError>>;
  businessError: BoundBusinessError | null;
  /** Focus the summary when multiple fields fail; otherwise the first field name. */
  focusTarget: string;
  /** Preserve non-secret draft input after binding (always true for validation). */
  preserveSafeDraft: true;
}>;

const backendCodeAliases: Readonly<Record<string, string>> = {
  NotBlank: 'REQUIRED',
  NotNull: 'REQUIRED',
  NotEmpty: 'REQUIRED',
  Required: 'REQUIRED',
  Email: 'INVALID_EMAIL',
  EmailFormat: 'INVALID_EMAIL',
  Pattern: 'INVALID_PHONE',
  Phone: 'INVALID_PHONE',
  Size: 'INVALID_FILE',
  FileSize: 'INVALID_FILE',
  ContentType: 'INVALID_FILE',
  Max: 'INVALID_FILE',
  Min: 'INVALID_FILE',
};

function normalizeBackendCode(code: string): string {
  return backendCodeAliases[code] ?? code.toUpperCase();
}

function bindFieldError(fieldError: NormalizedFieldError): BoundFieldError {
  return Object.freeze({
    field: fieldError.field,
    code: fieldError.code,
    messageKey: validationFallbackKey(normalizeBackendCode(fieldError.code)),
  });
}

/**
 * Binds 400/422 (and business-rule) envelope errors to form field state (L-009).
 * Does not auto-clear CAPTCHA tokens, files, or signed upload artifacts.
 */
export function bindFormValidationErrors(
  error: NormalizedApiError | null | undefined,
): FormValidationBinding | null {
  if (!error) return null;

  const fieldErrors = Object.freeze(error.fieldErrors.map(bindFieldError));
  const fieldErrorMap: Record<string, BoundFieldError> = {};
  for (const entry of fieldErrors) {
    // First error per field wins for focus/display stability.
    if (!(entry.field in fieldErrorMap)) {
      fieldErrorMap[entry.field] = entry;
    }
  }

  const hasBusinessOnly =
    fieldErrors.length === 0 &&
    (error.code === 'business.rule_violation' ||
      error.code === 'validation.failed' ||
      error.code === 'request.invalid' ||
      error.code === 'upload.failed');

  const businessError: BoundBusinessError | null = hasBusinessOnly
    ? Object.freeze({
        code: error.code,
        messageKey: validationFallbackKey(normalizeBackendCode(error.code)),
      })
    : fieldErrors.length === 0
      ? Object.freeze({
          code: error.code,
          messageKey: 'validation.fallback' as const,
        })
      : null;

  const focusTarget =
    fieldErrors.length > 1 ? 'summary' : (fieldErrors[0]?.field ?? 'summary');

  return Object.freeze({
    fieldErrors,
    fieldErrorMap: Object.freeze(fieldErrorMap),
    businessError,
    focusTarget,
    preserveSafeDraft: true,
  });
}

export function bindValidationFromFailure(
  failure: Pick<PublicApiFailure, 'failureKind' | 'error' | 'status'>,
): FormValidationBinding | null {
  if (
    failure.failureKind !== 'validation' &&
    failure.failureKind !== 'business-rule' &&
    failure.failureKind !== 'payload-too-large' &&
    failure.status !== 400 &&
    failure.status !== 422
  ) {
    return null;
  }
  return bindFormValidationErrors(failure.error);
}

/**
 * react-hook-form friendly entries: `{ type: code, message: messageKey }`.
 * Callers translate `message` through i18n (`t(messageKey)`).
 */
export function toReactHookFormErrors(
  binding: FormValidationBinding,
): Readonly<Record<string, { type: string; message: ValidationFallback }>> {
  const result: Record<string, { type: string; message: ValidationFallback }> = {};
  for (const [field, error] of Object.entries(binding.fieldErrorMap)) {
    result[field] = { type: error.code, message: error.messageKey };
  }
  return Object.freeze(result);
}
